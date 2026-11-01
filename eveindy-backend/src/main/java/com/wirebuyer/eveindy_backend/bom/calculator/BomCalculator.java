package com.wirebuyer.eveindy_backend.bom.calculator;

import com.wirebuyer.eveindy_backend.bom.domain.BomNode;
import com.wirebuyer.eveindy_backend.bom.domain.BomResult;
import com.wirebuyer.eveindy_backend.bom.domain.MaterialTotal;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.entity.ChildOverrideEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class BomCalculator {

    private final IndustryCatalog industryCatalog;

    public BomCalculator(IndustryCatalog industryCatalog) {
        this.industryCatalog = industryCatalog;
    }

    public BomResult calculate(
            List<RootPrintEntity> rootPrints,
            Map<Integer, Integer> productDepths,
            Set<Integer> boughtProductIds,
            Map<Integer, ChildOverrideEntity> childOverrides) {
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
            int me = 0;
            int te = 0;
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

}
