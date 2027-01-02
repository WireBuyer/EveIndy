package com.wirebuyer.eveindy_backend.bom.calculator;

import com.wirebuyer.eveindy_backend.bom.domain.BomNode;
import com.wirebuyer.eveindy_backend.bom.domain.BomResult;
import com.wirebuyer.eveindy_backend.bom.domain.MaterialTotal;
import com.wirebuyer.eveindy_backend.fees.JobFeeCalculator;
import com.wirebuyer.eveindy_backend.fees.JobFees;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.SystemIndices;
import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.StructureAssignments;
import com.wirebuyer.eveindy_backend.plan.entity.ChildOverrideEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import com.wirebuyer.eveindy_backend.structures.StructureCalculator;
import com.wirebuyer.eveindy_backend.structures.StructureSettings;
import com.wirebuyer.eveindy_backend.structures.domain.StructureConfig;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class BomCalculator {
    private final IndustryCatalog industryCatalog;
    private final SystemIndices systemIndices;
    private final JobFeeCalculator jobFeeCalculator;
    private final StructureCalculator structureCalculator;

    public BomCalculator(IndustryCatalog industryCatalog, SystemIndices systemIndices,
                         JobFeeCalculator jobFeeCalculator, StructureCalculator structureCalculator) {
        this.industryCatalog = industryCatalog;
        this.systemIndices = systemIndices;
        this.jobFeeCalculator = jobFeeCalculator;
        this.structureCalculator = structureCalculator;
    }

    public BomResult calculate(
            List<RootPrintEntity> rootPrints,
            Map<Integer, Integer> productDepths,
            Set<Integer> boughtProductIds,
            Map<Integer, ChildOverrideEntity> childOverrides,
            StructureAssignments structures) {
        // variables to hold the results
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
            ProductionBuildResult calculation = calculateProductionBuild(
                    structures, metadata, rootPrint.getMe(), rootPrint.getTe(),
                    runs, prints, requiredQuantity);
            for (MaterialTotal material : calculation.materials()) {
                materialTotals.merge(material.materialTypeID(), material, MaterialTotal::add);
            }
            // place root builds at depth zero
            builds.computeIfAbsent(0, depth -> new ArrayList<>()).add(calculation.node());
        }

        // process parents before children so their material requirements accumulate first
        var depthOrder = Map.Entry.<Integer, Integer>comparingByValue()
                .thenComparing(Map.Entry.comparingByKey());
        var orderedMaterials = productDepths.entrySet().stream()
                .sorted(depthOrder)
                .toList();
        for (Map.Entry<Integer, Integer> entry : orderedMaterials) {
            MaterialTotal materialTotal = materialTotals.get(entry.getKey());
            // skip materials with no accumulated demand
            if (materialTotal == null || materialTotal.quantity() <= 0) {
                continue;
            }

            // buy selected materials without expanding their production inputs
            if (boughtProductIds.contains(entry.getKey())) {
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
            // TODO: let the user set a default me/te in a plan instead of hardcoding
            //  overrides will still override their chosen default
            int me = 10;
            int te = 20;
            int prints = 1;
            // apply child print overrides when provided
            ChildOverrideEntity override = childOverrides.get(metadata.blueprintID());
            if (override != null) {
                me = override.getMe();
                te = override.getTe();
                prints = override.getPrints();
            }
            // round up runs per print to cover the combined material demand
            long runs = Math.ceilDiv(requiredQuantity, prints * metadata.outputPerRun());
            // calculate the child build and accumulate its own material requirements
            ProductionBuildResult calculation = calculateProductionBuild(
                    structures, metadata, me, te, runs, prints, requiredQuantity);
            for (MaterialTotal material : calculation.materials()) {
                materialTotals.merge(material.materialTypeID(), material, MaterialTotal::add);
            }
            // group the child build by its maximum dependency depth
            builds.computeIfAbsent(entry.getValue(), depth -> new ArrayList<>()).add(calculation.node());
        }
        double totalFee = builds.values().stream()
                .flatMap(List::stream)
                .mapToDouble(node -> node.fees().total())
                .sum();
        // return the grouped builds, all materials to buy, and total installation fees.
        // prices are left empty here; BomService adds them from the plan's pricing profile
        return new BomResult(builds, shoppingList, totalFee, Map.of());
    }

    private record ProductionBuildResult(BomNode node, List<MaterialTotal> materials) {}

    private ProductionBuildResult calculateProductionBuild(
            StructureAssignments structures,
            PrintMetadata metadata,
            int me, int te,
            long runs, int prints,
            long requiredQuantity) {
        StructureConfig structureConfig = structures.getStructure(metadata.blueprintID(), metadata.activity());
        StructureSettings structureSettings = structureCalculator.calculate(
                structureConfig, metadata.activity(), metadata.productGroupID(), metadata.productCategoryID());
        
        // backup check to only apply me if it's a manufacturing blueprint (reactions are 0)
        double blueprintMeFactor = metadata.activity() == Activity.MANUFACTURING
                ? (100.0 - me) / 100.0
                : 1.0;
        double structureMeFactor = structureSettings.materialModifier();
        double materialFactor = blueprintMeFactor * structureMeFactor;

        List<MaterialInput> inputs = industryCatalog.getMaterialInputs(metadata.blueprintID(), metadata.activity());
        JobFees fees = calculateFees(structureSettings, metadata, inputs, runs, prints);

        List<MaterialTotal> materials = new ArrayList<>(inputs.size());
        for (MaterialInput input : inputs) {
            double unroundedQuantityPerPrint = runs * input.baseQuantity() * materialFactor;
            long inputPerPrint = Math.max(runs,
                    (long) Math.ceil(Math.round(unroundedQuantityPerPrint * 100.0) / 100.0));
            long quantity = inputPerPrint * prints;
            materials.add(new MaterialTotal(input.materialTypeID(), input.materialName(), input.groupID(),
                    input.volume(), quantity));
        }

        long timePerPrint = calculateTime(metadata, te, runs, structureSettings.timeModifier());
        long producedQuantity = runs * prints * metadata.outputPerRun();
        BomNode node = new BomNode(metadata, me, te, runs, prints, requiredQuantity, producedQuantity,
                timePerPrint, fees, structures.overrideIdFor(metadata.blueprintID()));
        return new ProductionBuildResult(node, materials);
    }

    private JobFees calculateFees(StructureSettings structureSettings, PrintMetadata metadata,
                                 List<MaterialInput> inputs, long runs, int prints) {
        Double systemIndex = systemIndices.get(structureSettings.systemID(), metadata.activity());
        if (systemIndex == null) {
            throw new IllegalStateException("Missing system cost index for system ID: "
                    + structureSettings.systemID() + ", activity: " + metadata.activity());
        }

        double estimatedValuePerPrint = jobFeeCalculator.estimateProductionValue(inputs, runs);
        return jobFeeCalculator.calculateFees(estimatedValuePerPrint, prints,
                systemIndex, structureSettings.costModifier(), structureSettings.taxRate(),
                JobFeeCalculator.PRODUCTION_SCC_RATE);
    }

    private long calculateTime(PrintMetadata metadata, int te, long runs, double structureTimeModifier) {
        int industryLevel = 5;
        // TODO: use player skills
        boolean manufacturing = metadata.activity() == Activity.MANUFACTURING;
        double timeFactor = manufacturing ? 1.0 - te / 100.0 : 1.0;
        double skillFactor = manufacturing ? 1.0 - 0.04 * industryLevel : 1.0;

        return (long) Math.ceil(runs * metadata.activityTime() * timeFactor * skillFactor * structureTimeModifier);
    }

}
