package com.wirebuyer.eveindy_backend.bom.entity;

import com.wirebuyer.eveindy_backend.bom.model.PrintOverride;
import com.wirebuyer.eveindy_backend.bom.model.ProductionPrint;

import java.util.*;
// TODO: move this file to another package
public class Plan {

    private String planID;
    private final List<ProductionPrint> rootPrints = new ArrayList<>();
    private final Map<Integer, PrintOverride> printOverrides = new LinkedHashMap<>();
    private final Set<Integer> buyProductTypeIDs = new HashSet<>();
//    private String primaryManufacturingStructureID;
//    private String primaryReactionStructureID;
//    private final Map<Integer, String> structureOverrides = new LinkedHashMap<>();

    public Plan() {
        this.planID = UUID.randomUUID().toString();
    }

    public Plan(List<ProductionPrint> rootPrints) {
        this.planID = UUID.randomUUID().toString();
        this.rootPrints.addAll(rootPrints);
    }

    public List<ProductionPrint> getRootPrints() {
        return rootPrints;
    }
}
