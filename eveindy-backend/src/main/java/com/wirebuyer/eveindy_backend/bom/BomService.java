package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.bom.model.ProductionPrint;
import com.wirebuyer.eveindy_backend.bom.repo.IndustryRepository;
import org.springframework.stereotype.Service;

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

    public List<MaterialTotal> calculateMaterials(List<ProductionPrint> productionPrints) {
        // got the plan id from the user
        // get the plan info from the database
        // pull the plan data out like the list of root prints (simulated here with the param)

        Map<Integer, MaterialTotal> materialTotals = new LinkedHashMap<>();
        for (ProductionPrint productionPrint : productionPrints) {
            PrintMetadata metadata = metadataForPrint.get(productionPrint.blueprintID());
            if (metadata == null) {
                throw new IllegalArgumentException(
                        "Unknown production blueprint ID: " + productionPrint.blueprintID());
            }

            BomNode node = new BomNode(metadata, productionPrint);
            int runs = node.productionPrint().runs() == null ? 1 : node.productionPrint().runs();
            List<MaterialInput> inputs = materialsForPrint
                    .getOrDefault(node.metadata().blueprintID(), Map.of())
                    .getOrDefault(node.metadata().activityID(), List.of());

            for (MaterialInput input : inputs) {
                long quantity = input.baseQuantity() * runs * node.productionPrint().prints();
                materialTotals.merge(input.materialTypeID(),
                        new MaterialTotal(input.materialTypeID(), input.materialName(), quantity),
                        (existing, added) -> new MaterialTotal(existing.materialTypeID(),
                                existing.materialName(), existing.quantity() + added.quantity()));
            }
        }
        return new ArrayList<>(materialTotals.values());
    }
}
