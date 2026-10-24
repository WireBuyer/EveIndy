package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.bom.model.PrintOverride;
import com.wirebuyer.eveindy_backend.bom.model.ProductionPrint;

import java.util.*;

// Converts name-based simulated inputs into the ID-based calculation inputs.
public class BomInputHelper {
    private final Map<String, Integer> typeIDsForNames;

    public BomInputHelper(Map<Integer, PrintMetadata> metadataForPrint) {
        Map<String, Integer> typeIDs = new HashMap<>();
        for (PrintMetadata metadata : metadataForPrint.values()) {
            typeIDs.put(metadata.blueprintName(), metadata.blueprintID());
            typeIDs.put(metadata.productName(), metadata.productID());
        }
        this.typeIDsForNames = Map.copyOf(typeIDs);
    }

    public ProductionPrint productionPrint(String blueprintName, int me, int te, int runs, int prints) {
        return new ProductionPrint(typeIDFromName(blueprintName), me, te, runs, prints);
    }

    public Set<Integer> buyProducts(List<String> productNames) {
        Set<Integer> productTypeIDs = new HashSet<>();
        for (String productName : productNames) {
            productTypeIDs.add(typeIDFromName(productName));
        }
        return productTypeIDs;
    }

    public Map.Entry<Integer, PrintOverride> printOverride(String blueprintName, int me, int te, int prints) {
        int blueprintID = typeIDFromName(blueprintName);
        return Map.entry(blueprintID, new PrintOverride(blueprintID, me, te, prints));
    }

    private int typeIDFromName(String name) {
        Integer typeID = typeIDsForNames.get(name);
        if (typeID == null) {
            throw new IllegalArgumentException("Unknown type name: " + name);
        }
        return typeID;
    }
}
