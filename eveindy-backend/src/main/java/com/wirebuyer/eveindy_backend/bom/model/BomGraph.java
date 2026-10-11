package com.wirebuyer.eveindy_backend.bom.model;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Per-calculation data for the dependency graph. All roots and map keys are product IDs;
 * the print objects themselves identify their blueprints.
 *
 * @param rootIDs products selected through blueprint names
 * @param recipes eligible production recipes; terminal materials have no recipe entry
 * @param inputs base inputs per recipe run; terminal materials have empty input lists
 * @param names names of all discovered products, including terminal materials
 * @param depths maximum distance from a root, used to process parents before their dependencies
 * @param prints production settings for each buildable product, shared across all its parents
 */
public record BomGraph(Set<Integer> rootIDs,
                       Map<Integer, IndustryActivityProduct> recipes,
                       Map<Integer, List<IndustryActivityMaterial>> inputs,
                       Map<Integer, String> names,
                       Map<Integer, Integer> depths,
                       Map<Integer, ProductionPrint> prints) {

    public BomGraph() {
        this(new HashSet<>(), new HashMap<>(), new HashMap<>(),
                new HashMap<>(), new HashMap<>(), new HashMap<>());
    }
}
