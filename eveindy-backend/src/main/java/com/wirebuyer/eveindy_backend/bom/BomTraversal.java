package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class BomTraversal {

    private final IndustryCatalog industryCatalog;

    public BomTraversal(IndustryCatalog industryCatalog) {
        this.industryCatalog = industryCatalog;
    }

    public Map<Integer, Integer> validateAndGetDepths(List<RootPrintEntity> rootPrints) {
        Map<Integer, Integer> depths = new HashMap<>();
        Set<Integer> selectedProducts = new HashSet<>();
        Set<Integer> usedChildren = new HashSet<>();
        // Share cycle-free subtree results across all roots in this calculation.
        Map<Integer, Map<Integer, Integer>> cachedDepthsByBlueprint = new HashMap<>();
        Set<Integer> uncacheableBlueprints = new HashSet<>();

        // pass each root to the traversal function
        for (RootPrintEntity rootPrint : rootPrints) {
            PrintMetadata metadata = industryCatalog.getPrintMetadata(rootPrint.getBlueprintID());
            if (metadata == null) {
                throw new IllegalArgumentException("Unknown production blueprint ID: " + rootPrint.getBlueprintID());
            }

            // get the descendants and their depths
            Set<Integer> descendants = new HashSet<>();
            Map<Integer, Integer> rootDepths = new HashMap<>();
            Set<Integer> activePrints = new HashSet<>();
            traversePrint(metadata, 0, descendants, rootDepths, activePrints,
                    cachedDepthsByBlueprint, uncacheableBlueprints);

            // perform the validation to check if the current passed root is valid
            if (selectedProducts.contains(metadata.productID())) {
                throw new IllegalArgumentException(
                        metadata.blueprintName() + " cannot be selected because "
                                + metadata.productName() + " is already selected.");
            }
            if (usedChildren.contains(metadata.productID())) {
                throw new IllegalArgumentException(
                        metadata.blueprintName() + " cannot be selected because "
                                + metadata.productName() + " is already required by another selection.");
            }
            for (int selectedProduct : selectedProducts) {
                if (descendants.contains(selectedProduct)) {
                    String selectedProductName = industryCatalog.getPrintMetadataForProduct(selectedProduct)
                            .productName();
                    throw new IllegalArgumentException(
                            metadata.blueprintName() + " cannot be selected because it requires an existing root: "
                                    + selectedProductName + ".");
                }
            }

            selectedProducts.add(metadata.productID());
            usedChildren.addAll(descendants);
            rootDepths.forEach((productID, depth) -> depths.merge(productID, depth, Math::max));
        }
        return depths;
    }

    // Original traversal, retained for comparison.
    // private void traversePrint(
    //         PrintMetadata metadata,
    //         int depth,
    //         Set<Integer> descendants,
    //         Map<Integer, Integer> depths,
    //         Set<Integer> activePrints) {
    //     activePrints.add(metadata.blueprintID());
    //     List<MaterialInput> inputs = industryCatalog.getMaterialInputs(metadata.blueprintID(), metadata.activityID());
    //
    //     for (MaterialInput input : inputs) {
    //         int productID = input.materialTypeID();
    //         int materialDepth = depth + 1;
    //         descendants.add(productID);
    //         depths.merge(productID, materialDepth, Math::max);
    //
    //         PrintMetadata childMetadata = industryCatalog.getPrintMetadataForProduct(productID);
    //         if (childMetadata == null || activePrints.contains(childMetadata.blueprintID())) {
    //             continue;
    //         }
    //         traversePrint(childMetadata, materialDepth, descendants, depths, activePrints);
    //     }
    //     activePrints.remove(metadata.blueprintID());
    // }

    /** Reuses cycle-free subtree depths while preserving the existing recursion guard. */
    private void traversePrint(
            PrintMetadata metadata,
            int depth,
            Set<Integer> descendants,
            Map<Integer, Integer> depths,
            Set<Integer> activePrints,
            Map<Integer, Map<Integer, Integer>> cachedDepthsByBlueprint,
            Set<Integer> uncacheableBlueprints) {
        Map<Integer, Integer> relativeDepths = collectRelativeDepths(
                metadata, activePrints, cachedDepthsByBlueprint, uncacheableBlueprints
            );
        descendants.addAll(relativeDepths.keySet());

        // offset the subtree's relative depths by this blueprint's starting depth
        relativeDepths.forEach((productID, relativeDepth) ->
                depths.merge(productID, depth + relativeDepth, Math::max));
    }

    private Map<Integer, Integer> collectRelativeDepths(
            PrintMetadata print,
            Set<Integer> activePrints,
            Map<Integer, Map<Integer, Integer>> cachedDepthsByBlueprint,
            Set<Integer> uncacheableBlueprints) {
        // reuse completed depths when another branch reaches the same blueprint
        Map<Integer, Integer> cached = cachedDepthsByBlueprint.get(print.blueprintID());
        if (cached != null) {
            return cached;
        }

        activePrints.add(print.blueprintID());
        Map<Integer, Integer> relativeDepths = new HashMap<>();
        List<MaterialInput> inputs = industryCatalog.getMaterialInputs(print.blueprintID(), print.activityID());
        for (MaterialInput input : inputs) {
            int productID = input.materialTypeID();
            // count direct inputs even when the blueprint requires its own output
            relativeDepths.merge(productID, 1, Math::max);

            PrintMetadata child = industryCatalog.getPrintMetadataForProduct(productID);
            if (child == null) {
                continue;
            }
            if (activePrints.contains(child.blueprintID())) {
                // These results depend on the current path, so none of its ancestors may be cached.
                uncacheableBlueprints.addAll(activePrints);
                continue;
            }
            Map<Integer, Integer> childDepths = collectRelativeDepths(
                    child, activePrints, cachedDepthsByBlueprint, uncacheableBlueprints);
            // child depths are relative to the child blueprint, so add one for its parent
            childDepths.forEach((childProductID, childDepth) -> {
                int depthFromCurrentBlueprint = childDepth + 1;
                relativeDepths.merge(childProductID, depthFromCurrentBlueprint, Math::max);
            });
        }
        activePrints.remove(print.blueprintID());

        if (!uncacheableBlueprints.contains(print.blueprintID())) {
            cachedDepthsByBlueprint.put(print.blueprintID(), relativeDepths);
        }
        return relativeDepths;
    }
}
