package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.bom.model.PrintOverride;
import com.wirebuyer.eveindy_backend.bom.model.ProductionPrint;
import com.wirebuyer.eveindy_backend.bom.repo.IndustryRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;

@Service
public class BomService {

    private final Map<Integer, PrintMetadata> printMetadataForProduct;
    private final Map<Integer, Map<Integer, List<MaterialInput>>> materialsForPrint;
    private final BomInputHelper inputHelper;

    public BomService(IndustryRepository industryRepository, BomInputHelper inputHelper) {
        Map<Integer, PrintMetadata> productMetadata = new HashMap<>();
        for (PrintMetadata metadata : inputHelper.getMetadataForPrint().values()) {
            productMetadata.put(metadata.productID(), metadata);
        }
        this.printMetadataForProduct = Map.copyOf(productMetadata);

        Map<Integer, Map<Integer, List<MaterialInput>>> materials = new HashMap<>();
        for (MaterialInput input : industryRepository.loadMaterialInputs()) {
            materials.computeIfAbsent(input.blueprintID(), id -> new HashMap<>())
                    .computeIfAbsent(input.activityID(), id -> new ArrayList<>())
                    .add(input);
        }
        materials.replaceAll((blueprintID, activities) -> {
            activities.replaceAll((activityID, inputs) -> List.copyOf(inputs));
            return Map.copyOf(activities);
        });
        this.materialsForPrint = Map.copyOf(materials);
        this.inputHelper = inputHelper;
    }

    public BomResult calculateBom() {
        // got the plan id from the user
        // get the plan info from the database
        // pull the plan data out like the list of root prints (simulated below)
        List<ProductionPrint> productionPrints = List.of(
//                new ProductionPrint(inputHelper.typeIDFromName("Vexor Blueprint"), 0, 0, 1, 1),
                new ProductionPrint(inputHelper.typeIDFromName("Raven Blueprint"), 0, 0, 1, 1)
        );

        // use the buyProductTypeIDs to prevent recursion of those marked ids
        Set<Integer> buyProductTypeIDs = Set.of(
                inputHelper.typeIDFromName("Nitrogen Fuel Block"),
                inputHelper.typeIDFromName("Hydrogen Fuel Block"),
                inputHelper.typeIDFromName("Helium Fuel Block"),
                inputHelper.typeIDFromName("Oxygen Fuel Block")
        );

        List<PrintOverride> overrides = List.of(
//                new PrintOverride(inputHelper.typeIDFromName("Life Support Backup Unit Blueprint"), 7, 0, 1),
//                new PrintOverride(inputHelper.typeIDFromName("Capital Jump Drive Blueprint"), 10, 0, 1),
//                new PrintOverride(inputHelper.typeIDFromName("Auto-Integrity Preservation Seal Blueprint"), 10, 0, 1)
        );
        Map<Integer, PrintOverride> printOverrides = new LinkedHashMap<>();
        for (PrintOverride override : overrides) {
            printOverrides.put(override.blueprintID(), override);
        }

        Map<Integer, Integer> depths = validateAndGetDepths(productionPrints);

        Map<Integer, MaterialTotal> materialTotals = new LinkedHashMap<>();
        Map<Integer, List<BomNode>> builds = new LinkedHashMap<>();
        List<MaterialTotal> shoppingList = new ArrayList<>();
        for (ProductionPrint productionPrint : productionPrints) {
            PrintMetadata metadata = inputHelper.getMetadataForPrint().get(productionPrint.blueprintID());
            if (metadata == null) {
                throw new IllegalArgumentException(
                        "Unknown production blueprint ID: " + productionPrint.blueprintID());
            }

            long runs = productionPrint.runs();
            int prints = productionPrint.prints();
            long requiredQuantity = runs * prints * metadata.outputPerRun();
            BomNode node = calculateBuild(metadata, productionPrint.me(), productionPrint.te(), runs,
                    prints, requiredQuantity, materialTotals);
            builds.computeIfAbsent(0, depth -> new ArrayList<>()).add(node);
        }

        for (Map.Entry<Integer, Integer> entry : depths.entrySet().stream()
                .sorted(Map.Entry.<Integer, Integer>comparingByValue()
                        .thenComparing(Map.Entry.comparingByKey()))
                .toList()) {
            MaterialTotal materialTotal = materialTotals.get(entry.getKey());
            if (materialTotal == null || materialTotal.quantity() <= 0) {
                continue;
            }

            if (buyProductTypeIDs.contains(entry.getKey())) {
                shoppingList.add(materialTotal);
                continue;
            }

            PrintMetadata metadata = printMetadataForProduct.get(entry.getKey());
            if (metadata == null) {
                shoppingList.add(materialTotal);
                continue;
            }

            long requiredQuantity = materialTotal.quantity();
            int me = 0;
            int te = 0;
            int prints = 1;
            PrintOverride override = printOverrides.get(metadata.blueprintID());
            if (override != null) {
                me = override.me();
                te = override.te();
                prints = override.prints();
            }
            long runs = Math.ceilDiv(requiredQuantity, prints * metadata.outputPerRun());
            BomNode node = calculateBuild(metadata, me, te, runs, prints,
                    requiredQuantity, materialTotals);
            builds.computeIfAbsent(entry.getValue(), depth -> new ArrayList<>()).add(node);
        }
        printBuilds(builds);
        printShoppingList(shoppingList);
        return new BomResult(builds, shoppingList);
    }

    private BomNode calculateBuild(PrintMetadata metadata, int me, int te, long runs, int prints,
                                   long requiredQuantity, Map<Integer, MaterialTotal> materialTotals) {
        long materialPercent = metadata.activityID() == 1 ? 100L - me : 100L;
        List<MaterialInput> inputs = materialsForPrint
                .getOrDefault(metadata.blueprintID(), Map.of())
                .getOrDefault(metadata.activityID(), List.of());

        for (MaterialInput input : inputs) {
            long inputPerPrint = Math.ceilDiv(
                    runs * Math.max(100L, input.baseQuantity() * materialPercent), 100L);
            long quantity = inputPerPrint * prints;
            materialTotals.merge(input.materialTypeID(),
                    new MaterialTotal(input.materialTypeID(), input.materialName(), input.groupID(), quantity),
                    (existing, added) -> new MaterialTotal(existing.materialTypeID(),
                            existing.materialName(), existing.groupID(), existing.quantity() + added.quantity()));
        }

        long producedQuantity = runs * prints * metadata.outputPerRun();
        long timePerPrint = calculateTime(metadata, te, runs);
        return new BomNode(metadata, me, te, runs, prints, requiredQuantity, producedQuantity, timePerPrint);
    }

    private long calculateTime(PrintMetadata metadata, int te, long runs) {
        long timePercent = metadata.activityID() == 1
                ? 100L - te
                : 100L;

        return Math.ceilDiv(
                runs * metadata.activityTime() * timePercent,
                100L);
    }

    private void printBuilds(Map<Integer, List<BomNode>> builds) {
        int nameWidth = Math.max("Product".length(), builds.values().stream()
                .flatMap(List::stream)
                .mapToInt(node -> node.metadata().productName().length())
                .max().orElse(0));

        for (Map.Entry<Integer, List<BomNode>> entry : builds.entrySet()) {
            System.out.println("----- depth " + entry.getKey() + " -----");
            for (BomNode node : entry.getValue()) {
                Duration duration = Duration.ofSeconds(node.timePerPrint());
                // Display duration years as 365 days.
                long years = duration.toDays() / 365;
                long days = duration.toDays() % 365;
                StringJoiner formattedTime = new StringJoiner(" ");
                if (years > 0) {
                    formattedTime.add(years + "y");
                }
                if (days > 0) {
                    formattedTime.add(days + "d");
                }
                if (duration.toHoursPart() > 0) {
                    formattedTime.add(duration.toHoursPart() + "h");
                }
                if (duration.toMinutesPart() > 0) {
                    formattedTime.add(duration.toMinutesPart() + "m");
                }
                if (duration.toSecondsPart() > 0) {
                    formattedTime.add(duration.toSecondsPart() + "s");
                }
                System.out.printf(Locale.US, "%-" + nameWidth + "s  %,12d  %12s%n",
                        node.metadata().productName(), node.requiredQuantity(), formattedTime);
            }
        }
    }

    private void printShoppingList(List<MaterialTotal> shoppingList) {
        int nameWidth = Math.max("Material".length(), shoppingList.stream()
                .mapToInt(material -> material.materialName().length())
                .max().orElse(0));

        System.out.println("----- shopping list -----");
        for (MaterialTotal material : shoppingList) {
            System.out.printf(Locale.US, "%-" + nameWidth + "s  %,12d%n",
                    material.materialName(), material.quantity());
        }
    }

    public Map<Integer, Integer> validateAndGetDepths(List<ProductionPrint> productionPrints) {
        Map<Integer, Integer> depths = new HashMap<>();
        Set<Integer> selectedProducts = new HashSet<>();
        Set<Integer> usedChildren = new HashSet<>();

        for (ProductionPrint productionPrint : productionPrints) {
            PrintMetadata metadata = inputHelper.getMetadataForPrint().get(productionPrint.blueprintID());
            if (metadata == null) {
                throw new IllegalArgumentException(
                        "Unknown production blueprint ID: " + productionPrint.blueprintID());
            }

            Set<Integer> descendants = new HashSet<>();
            Map<Integer, Integer> rootDepths = new HashMap<>();
            Set<Integer> activePrints = new HashSet<>();
            accumulateMaterials(metadata, 0, descendants, rootDepths, activePrints);

            if (selectedProducts.contains(metadata.productID())) {
                throw new IllegalArgumentException(metadata.blueprintName()
                        + " cannot be selected because " + metadata.productName() + " is already selected.");
            }
            if (usedChildren.contains(metadata.productID())) {
                throw new IllegalArgumentException(metadata.blueprintName()
                        + " cannot be selected because " + metadata.productName()
                        + " is already required by another selection.");
            }
            for (int selectedProduct : selectedProducts) {
                if (descendants.contains(selectedProduct)) {
                    throw new IllegalArgumentException(metadata.blueprintName()
                            + " cannot be selected because it requires an existing root: "
                            + printMetadataForProduct.get(selectedProduct).productName() + ".");
                }
            }

            selectedProducts.add(metadata.productID());
            usedChildren.addAll(descendants);
            rootDepths.forEach((productID, depth) -> depths.merge(productID, depth, Math::max));
        }
        return depths;
    }

    private void accumulateMaterials(PrintMetadata metadata, int depth, Set<Integer> descendants,
                                     Map<Integer, Integer> depths, Set<Integer> activePrints) {
        activePrints.add(metadata.blueprintID());
        List<MaterialInput> inputs = materialsForPrint
                .getOrDefault(metadata.blueprintID(), Map.of())
                .getOrDefault(metadata.activityID(), List.of());

        for (MaterialInput input : inputs) {
            int productID = input.materialTypeID();
            int materialDepth = depth + 1;
            descendants.add(productID);
            depths.merge(productID, materialDepth, Math::max);

            PrintMetadata childMetadata = printMetadataForProduct.get(productID);
            if (childMetadata == null || activePrints.contains(childMetadata.blueprintID())) {
                continue;
            }
            accumulateMaterials(childMetadata, materialDepth, descendants, depths, activePrints);
        }
        activePrints.remove(metadata.blueprintID());
    }
}
