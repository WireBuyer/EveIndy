package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.bom.repo.IndustryRepository;
import org.springframework.stereotype.Component;

import java.util.*;

// Holds print metadata and converts name-based inputs into ID-based calculation inputs.
@Component
public class BomInputHelper {
    private final Map<String, Integer> typeIDsForNames;
    private final Map<Integer, PrintMetadata> metadataForPrint;

    public BomInputHelper(IndustryRepository industryRepository) {
        Map<String, Integer> typeIDs = new HashMap<>();
        Map<Integer, PrintMetadata> printMetadata = new LinkedHashMap<>();
        for (PrintMetadata metadata : industryRepository.loadPrintMetadata()) {
            typeIDs.put(metadata.blueprintName(), metadata.blueprintID());
            typeIDs.put(metadata.productName(), metadata.productID());
            printMetadata.put(metadata.blueprintID(), metadata);
        }
        this.typeIDsForNames = Map.copyOf(typeIDs);
        this.metadataForPrint = Collections.unmodifiableMap(printMetadata);
    }

    public Map<Integer, PrintMetadata> getMetadataForPrint() {
        return metadataForPrint;
    }

    public int typeIDFromName(String name) {
        Integer typeID = typeIDsForNames.get(name);
        if (typeID == null) {
            throw new IllegalArgumentException("Unknown type name: " + name);
        }
        return typeID;
    }
}
