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

    /**
     * Checks that the plan's roots don't conflict, then returns the depth of every product they need.
     * Traverses the full tree: bought prints are ignored here.
     *
     * @return product type ID -> its deepest layer across all roots (1 = direct input of a root)
     * @throws IllegalArgumentException if a root is unknown, repeated, or conflicts with another root
     */
    public Map<Integer, Integer> validateAndGetDepths(List<RootPrintEntity> rootPrints) {
        // empty bought set = full traversal
        return traverseRoots(rootPrints, Set.of(), true);
    }

    /** Depths that stop at bought prints. Does not validate the roots. */
    public Map<Integer, Integer> getDepths(List<RootPrintEntity> rootPrints, Set<Integer> buyBlueprints) {
        return traverseRoots(rootPrints, buyBlueprints, false);
    }

    private Map<Integer, Integer> traverseRoots(List<RootPrintEntity> rootPrints,
                                                Set<Integer> buyBlueprints, boolean validate) {
        Map<Integer, Integer> depths = new HashMap<>();
        Set<Integer> selectedProducts = new HashSet<>();
        Set<Integer> usedChildren = new HashSet<>();
        // Share cycle-free subtree results across all roots in this calculation.
        Map<Integer, Map<Integer, Integer>> cachedDepthsByBlueprint = new HashMap<>();
        Set<Integer> uncacheableBlueprints = new HashSet<>();

        for (RootPrintEntity rootPrint : rootPrints) {
            PrintMetadata metadata = industryCatalog.getPrintMetadata(rootPrint.getBlueprintID());
            if (metadata == null) {
                throw new IllegalArgumentException("Unknown production blueprint ID: " + rootPrint.getBlueprintID());
            }

            // get the depth of each product this root needs, without going below prints marked as buy
            Map<Integer, Integer> rootDepths = computeDescendantDepths(metadata, new HashSet<>(),
                    cachedDepthsByBlueprint, uncacheableBlueprints, buyBlueprints);

            // check this root against the earlier roots; throws on a conflict
            if (validate) {
                Set<Integer> descendants = rootDepths.keySet();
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
            }

            // keep the deepest depth for products shared by several roots
            rootDepths.forEach((productID, depth) -> depths.merge(productID, depth, Math::max));
        }
        return depths;
    }

    /** Reuses cycle-free subtree depths while preserving the existing recursion guard. */
    private Map<Integer, Integer> computeDescendantDepths(
            PrintMetadata print,
            Set<Integer> activePrints,
            Map<Integer, Map<Integer, Integer>> cachedDepthsByBlueprint,
            Set<Integer> uncacheableBlueprints,
            Set<Integer> buyBlueprints) {
        // reuse completed depths when another branch reaches the same blueprint
        Map<Integer, Integer> cached = cachedDepthsByBlueprint.get(print.blueprintID());
        if (cached != null) {
            return cached;
        }

        activePrints.add(print.blueprintID());
        Map<Integer, Integer> relativeDepths = new HashMap<>();
        List<MaterialInput> inputs = industryCatalog.getMaterialInputs(print.blueprintID(), print.activity());
        for (MaterialInput input : inputs) {
            int productID = input.materialTypeID();
            // count direct inputs even when the blueprint requires its own output
            relativeDepths.merge(productID, 1, Math::max);

            PrintMetadata child = industryCatalog.getPrintMetadataForProduct(productID);
            if (child == null || buyBlueprints.contains(child.blueprintID())) {
                // bought prints keep their own depth but their inputs are not traversed
                continue;
            }
            if (activePrints.contains(child.blueprintID())) {
                // These results depend on the current path, so none of its ancestors may be cached.
                uncacheableBlueprints.addAll(activePrints);
                continue;
            }
            Map<Integer, Integer> childDepths = computeDescendantDepths(
                    child, activePrints, cachedDepthsByBlueprint, uncacheableBlueprints, buyBlueprints);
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
