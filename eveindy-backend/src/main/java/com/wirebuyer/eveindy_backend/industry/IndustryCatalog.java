package com.wirebuyer.eveindy_backend.industry;

import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.industry.repo.IndustryRepository;
import org.springframework.stereotype.Component;

import java.util.*;

// Immutable reference-data lookups shared by industry features.
@Component
public class IndustryCatalog {
    private final Map<String, Integer> nameToTypeId;
    private final Map<Integer, PrintMetadata> blueprintIdToMetadata;
    private final Map<Integer, PrintMetadata> productIdToMetadata;
    private final Map<Integer, Map<Integer, List<MaterialInput>>> materialsForPrint;

    public IndustryCatalog(IndustryRepository industryRepository) {
        Map<String, Integer> typeIDs = new HashMap<>();
        Map<Integer, PrintMetadata> printMetadata = new LinkedHashMap<>();
        for (PrintMetadata metadata : industryRepository.loadPrintMetadata()) {
            typeIDs.put(metadata.blueprintName(), metadata.blueprintID());
            typeIDs.put(metadata.productName(), metadata.productID());
            printMetadata.put(metadata.blueprintID(), metadata);
        }
        this.nameToTypeId = Map.copyOf(typeIDs);
        this.blueprintIdToMetadata = Collections.unmodifiableMap(printMetadata);

        Map<Integer, PrintMetadata> productMetadata = new HashMap<>();
        for (PrintMetadata metadata : printMetadata.values()) {
            productMetadata.put(metadata.productID(), metadata);
        }
        this.productIdToMetadata = Map.copyOf(productMetadata);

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

    // Returns null when the catalog has no recipe for the blueprint or product.
    public PrintMetadata getPrintMetadata(int blueprintID) {
        return blueprintIdToMetadata.get(blueprintID);
    }

    public PrintMetadata getPrintMetadataForProduct(int productID) {
        return productIdToMetadata.get(productID);
    }

    public List<MaterialInput> getMaterialInputs(int blueprintID, int activityID) {
        return materialsForPrint.getOrDefault(blueprintID, Map.of())
                .getOrDefault(activityID, List.of());
    }

    public int typeIDFromName(String name) {
        Integer typeID = nameToTypeId.get(name);
        if (typeID == null) {
            throw new IllegalArgumentException("Unknown type name: " + name);
        }
        return typeID;
    }
}
