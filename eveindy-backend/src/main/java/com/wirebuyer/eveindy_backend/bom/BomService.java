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

    private final Map<Integer, PrintMetadata> metadataForPrint;
    private final Map<Integer, PrintMetadata> printMetadataForProduct;
    private final Map<Integer, Map<Integer, List<MaterialInput>>> materialsForPrint;

    public BomService(IndustryRepository industryRepository) {
        Map<Integer, PrintMetadata> printMetadata = new HashMap<>();
        Map<Integer, PrintMetadata> productMetadata = new HashMap<>();
        for (PrintMetadata metadata : industryRepository.loadPrintMetadata()) {
            printMetadata.put(metadata.blueprintID(), metadata);
            productMetadata.put(metadata.productID(), metadata);
        }
        this.metadataForPrint = Map.copyOf(printMetadata);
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
    }

    public BomResult calculateBom(List<ProductionPrint> productionPrints) {
        // got the plan id from the user
        // get the plan info from the database
        // pull the plan data out like the list of root prints (simulated here with the param)
        // use the buyProductTypeIDs to prevent recursion of those marked ids
        Set<Integer> buyProductTypeIDs = new HashSet<>(Set.of(4051, 4246, 4247, 4312));

        Map<Integer, PrintOverride> printOverrides = Map.ofEntries(
                Map.entry(57523, new PrintOverride(57523, 1, 7, 0)),
                Map.entry(21026, new PrintOverride(21026, 1, 10, 0)),
                Map.entry(57515, new PrintOverride(57515, 1, 10, 0))
        );

        Map<Integer, Integer> depths = validateAndGetDepths(productionPrints);

        Map<Integer, MaterialTotal> materialTotals = new LinkedHashMap<>();
        Map<Integer, List<BomNode>> builds = new LinkedHashMap<>();
        List<MaterialTotal> shoppingList = new ArrayList<>();
        for (ProductionPrint productionPrint : productionPrints) {
            PrintMetadata metadata = metadataForPrint.get(productionPrint.blueprintID());
            if (metadata == null) {
                throw new IllegalArgumentException(
                        "Unknown production blueprint ID: " + productionPrint.blueprintID());
            }

            long runs = productionPrint.runs();
            int prints = productionPrint.prints();
            long requiredQuantity = runs * prints * metadata.outputPerRun();
            BomNode node = calculateBuild(metadata, runs, prints, productionPrint.me(),
                    productionPrint.te(), requiredQuantity, materialTotals);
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
            int prints = 1;
            int me = 0;
            int te = 0;
            PrintOverride override = printOverrides.get(metadata.blueprintID());
            if (override != null) {
                prints = override.prints();
                me = override.me();
                te = override.te();
            }
            long runs = Math.ceilDiv(requiredQuantity, prints * metadata.outputPerRun());
            BomNode node = calculateBuild(metadata, runs, prints, me, te,
                    requiredQuantity, materialTotals);
            builds.computeIfAbsent(entry.getValue(), depth -> new ArrayList<>()).add(node);
        }
        printBuilds(builds);
        return new BomResult(builds, shoppingList);
    }

    private BomNode calculateBuild(PrintMetadata metadata, long runs, int prints, int me, int te,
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
                    new MaterialTotal(input.materialTypeID(), input.materialName(), quantity),
                    (existing, added) -> new MaterialTotal(existing.materialTypeID(),
                            existing.materialName(), existing.quantity() + added.quantity()));
        }

        long producedQuantity = runs * prints * metadata.outputPerRun();
        return new BomNode(metadata, prints, me, te, runs, requiredQuantity, producedQuantity, 1);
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

    private Map<Integer, Integer> validateAndGetDepths(List<ProductionPrint> productionPrints) {
        Map<Integer, Integer> depths = new HashMap<>();
        Set<Integer> selectedProducts = new HashSet<>();
        Set<Integer> usedChildren = new HashSet<>();

        for (ProductionPrint productionPrint : productionPrints) {
            PrintMetadata metadata = metadataForPrint.get(productionPrint.blueprintID());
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
