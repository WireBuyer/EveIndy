package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.domain.BomNode;
import com.wirebuyer.eveindy_backend.bom.domain.BomResult;
import com.wirebuyer.eveindy_backend.bom.domain.MaterialTotal;
import com.wirebuyer.eveindy_backend.bom.model.PrintOverride;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.PlanRepository;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class BomService {

    private final IndustryCatalog industryCatalog;
    private final PlanRepository planRepository;

    public BomService(IndustryCatalog industryCatalog, PlanRepository planRepository) {
        this.planRepository = planRepository;
        this.industryCatalog = industryCatalog;
    }

    @Transactional(readOnly = true)
    public BomResult calculateBom(long dbId, UUID planId) {
        // load the plan only if it belongs to the current user
        PlanEntity planEntity = planRepository.findByIdAndUser_Id(planId, dbId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
        List<RootPrintEntity> rootPrints = planEntity.getRootPrints();
        // use the buyProductTypeIDs to prevent recursion of those marked ids
        Set<Integer> buyProductTypeIDs = Set.of(
                industryCatalog.typeIDFromName("Nitrogen Fuel Block"),
                industryCatalog.typeIDFromName("Hydrogen Fuel Block"),
                industryCatalog.typeIDFromName("Helium Fuel Block"),
                industryCatalog.typeIDFromName("Oxygen Fuel Block"));
        List<PrintOverride> overrides = List.of(
//                new PrintOverride(industryCatalog.typeIDFromName("Life Support Backup Unit Blueprint"), 7, 0, 1),
//                new PrintOverride(industryCatalog.typeIDFromName("Capital Jump Drive Blueprint"), 10, 0, 1),
//                new PrintOverride(industryCatalog.typeIDFromName("Auto-Integrity Preservation Seal Blueprint"), 10, 0, 1)
        );
        // get the child print overrides
        Map<Integer, PrintOverride> printOverrides = new LinkedHashMap<>();
        for (PrintOverride override : overrides) {
            printOverrides.put(override.blueprintID(), override);
        }

        // get the depth of each print
        Map<Integer, Integer> depths = validateAndGetDepths(rootPrints);

        Map<Integer, MaterialTotal> materialTotals = new LinkedHashMap<>();
        Map<Integer, List<BomNode>> builds = new LinkedHashMap<>();
        List<MaterialTotal> shoppingList = new ArrayList<>();
        // calculate root builds and accumulate their material requirements
        for (RootPrintEntity rootPrint : rootPrints) {
            // reject roots whose blueprints are missing from the catalog
            PrintMetadata metadata = industryCatalog.getPrintMetadata(rootPrint.getBlueprintID());
            if (metadata == null) {
                throw new IllegalArgumentException("Unknown production blueprint ID: " + rootPrint.getBlueprintID());
            }

            long runs = rootPrint.getRuns();
            int prints = rootPrint.getPrints();
            long requiredQuantity = runs * prints * metadata.outputPerRun();
            BomNode node = calculateBuild(
                    metadata, rootPrint.getMe(), rootPrint.getTe(),
                    runs, prints, requiredQuantity, materialTotals);
            // place root builds at depth zero
            builds.computeIfAbsent(0, depth -> new ArrayList<>()).add(node);
        }

        // process parents before children so their material requirements accumulate first
        var depthOrder = Map.Entry.<Integer, Integer>comparingByValue()
                .thenComparing(Map.Entry.comparingByKey());
        var orderedMaterials = depths.entrySet().stream()
                .sorted(depthOrder)
                .toList();
        for (Map.Entry<Integer, Integer> entry : orderedMaterials) {
            MaterialTotal materialTotal = materialTotals.get(entry.getKey());
            // skip materials with no accumulated demand
            if (materialTotal == null || materialTotal.quantity() <= 0) {
                continue;
            }

            // buy selected materials without expanding their production inputs
            if (buyProductTypeIDs.contains(entry.getKey())) {
                shoppingList.add(materialTotal);
                continue;
            }
            // buy materials that have no production recipe
            PrintMetadata metadata = industryCatalog.getPrintMetadataForProduct(entry.getKey());
            if (metadata == null) {
                shoppingList.add(materialTotal);
                continue;
            }

            long requiredQuantity = materialTotal.quantity();
            int me = 0;
            int te = 0;
            int prints = 1;
            // apply child print overrides when provided
            PrintOverride override = printOverrides.get(metadata.blueprintID());
            if (override != null) {
                me = override.me();
                te = override.te();
                prints = override.prints();
            }
            // round up runs per print to cover the combined material demand
            long runs = Math.ceilDiv(requiredQuantity, prints * metadata.outputPerRun());
            // calculate the child build and accumulate its own material requirements
            BomNode node = calculateBuild(metadata, me, te, runs, prints, requiredQuantity, materialTotals);
            // group the child build by its maximum dependency depth
            builds.computeIfAbsent(entry.getValue(), depth -> new ArrayList<>()).add(node);
        }
        // return the grouped builds and all materials that need to be bought
        return new BomResult(builds, shoppingList);
    }

    private BomNode calculateBuild(
            PrintMetadata metadata,
            int me, int te,
            long runs, int prints,
            long requiredQuantity,
            Map<Integer, MaterialTotal> materialTotals) {
        long materialPercent = metadata.activityID() == 1 ? 100L - me : 100L;
        List<MaterialInput> inputs = industryCatalog.getMaterialInputs(metadata.blueprintID(), metadata.activityID());

        for (MaterialInput input : inputs) {
            long inputPerPrint = Math.ceilDiv(runs * Math.max(100L, input.baseQuantity() * materialPercent), 100L);
            long quantity = inputPerPrint * prints;
            materialTotals.merge(input.materialTypeID(),
                    new MaterialTotal(input.materialTypeID(), input.materialName(), input.groupID(), quantity),
                    MaterialTotal::add
            );
        }

        long producedQuantity = runs * prints * metadata.outputPerRun();
        long timePerPrint = calculateTime(metadata, te, runs);
        return new BomNode(metadata, me, te, runs, prints, requiredQuantity, producedQuantity, timePerPrint);
    }

    private long calculateTime(PrintMetadata metadata, int te, long runs) {
        int industryLevel = 5;
        boolean manufacturing = metadata.activityID() == 1;
        double timeFactor = manufacturing ? 1.0 - te / 100.0 : 1.0;
        double skillFactor = manufacturing ? 1.0 - 0.04 * industryLevel : 1.0;

        return (long) Math.ceil(runs * metadata.activityTime() * timeFactor * skillFactor);
    }

    public Map<Integer, Integer> validateAndGetDepths(List<RootPrintEntity> rootPrints) {
        Map<Integer, Integer> depths = new HashMap<>();
        Set<Integer> selectedProducts = new HashSet<>();
        Set<Integer> usedChildren = new HashSet<>();

        for (RootPrintEntity rootPrint : rootPrints) {
            PrintMetadata metadata = industryCatalog.getPrintMetadata(rootPrint.getBlueprintID());
            if (metadata == null) {
                throw new IllegalArgumentException("Unknown production blueprint ID: " + rootPrint.getBlueprintID());
            }

            Set<Integer> descendants = new HashSet<>();
            Map<Integer, Integer> rootDepths = new HashMap<>();
            Set<Integer> activePrints = new HashSet<>();
            accumulateMaterials(metadata, 0, descendants, rootDepths, activePrints);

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

    private void accumulateMaterials(
            PrintMetadata metadata,
            int depth,
            Set<Integer> descendants,
            Map<Integer, Integer> depths,
            Set<Integer> activePrints) {
        activePrints.add(metadata.blueprintID());
        List<MaterialInput> inputs = industryCatalog.getMaterialInputs(metadata.blueprintID(), metadata.activityID());

        for (MaterialInput input : inputs) {
            int productID = input.materialTypeID();
            int materialDepth = depth + 1;
            descendants.add(productID);
            depths.merge(productID, materialDepth, Math::max);

            PrintMetadata childMetadata = industryCatalog.getPrintMetadataForProduct(productID);
            if (childMetadata == null || activePrints.contains(childMetadata.blueprintID())) {
                continue;
            }
            accumulateMaterials(childMetadata, materialDepth, descendants, depths, activePrints);
        }
        activePrints.remove(metadata.blueprintID());
    }
}
