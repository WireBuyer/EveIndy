package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.model.BomGraph;
import com.wirebuyer.eveindy_backend.bom.model.IndustryActivityMaterial;
import com.wirebuyer.eveindy_backend.bom.model.IndustryActivityProduct;
import com.wirebuyer.eveindy_backend.bom.model.ProductionPrint;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class BomCalculator {

    /** Calculate terminal material totals and write calculated runs back to the graph's prints. */
    public List<MaterialTotal> calculate(BomGraph graph) {
        // Process maximum-depth layers shallowest first. Every parent then contributes
        // demand before a shared component's runs or a terminal material's total is calculated.
        Map<Integer, List<Integer>> productsByDepth = new HashMap<>();
        graph.depths().forEach((productID, depth) ->
                productsByDepth.computeIfAbsent(depth, ignored -> new ArrayList<>()).add(productID));
        List<Integer> orderedDepths = new ArrayList<>(productsByDepth.keySet());
        Collections.sort(orderedDepths);

        // Demand is in product units, combined across all parents, and starts fresh for each calculation.
        Map<Integer, Long> demand = new HashMap<>();
        List<MaterialTotal> totals = new ArrayList<>();
        for (int depth : orderedDepths) {
            for (int productID : productsByDepth.get(depth)) {
                boolean root = graph.rootIDs().contains(productID);
                long required = demand.getOrDefault(productID, 0L);
                // Roots are built even though they have no incoming demand.
                if (!root && required <= 0) {
                    continue;
                }

                IndustryActivityProduct recipe = graph.recipes().get(productID);
                if (recipe == null) {
                    // All parents have contributed, so this terminal material's total is now final.
                    totals.add(new MaterialTotal(productID, graph.names().get(productID), required));
                    continue;
                }

                ProductionPrint print = graph.prints().get(productID);
                // Roots use one run. Children round combined demand up by the recipe's output per run.
                print.setRuns(root ? 1 : Math.ceilDiv(required, recipe.quantity()));
                for (IndustryActivityMaterial material : graph.inputs().get(productID)) {
                    // Checked arithmetic rejects overflow instead of silently returning incorrect quantities.
                    long quantity = Math.multiplyExact(print.getRuns(), (long) material.quantity());
                    demand.merge(material.materialTypeID(), quantity, Math::addExact);
                }
            }
        }
        return List.copyOf(totals);
    }
}
