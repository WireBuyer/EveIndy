package com.wirebuyer.eveindy_backend.bom.dto;

import com.wirebuyer.eveindy_backend.bom.BomNode;
import com.wirebuyer.eveindy_backend.bom.BomResult;
import com.wirebuyer.eveindy_backend.bom.MaterialTotal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// API response with builds grouped by depth and a shopping list.
public record BomResponse(
        Map<Integer, List<BomNodeDto>> builds,
        List<MaterialTotal> shoppingList
) {
    public static BomResponse from(BomResult result) {
         Map<Integer, List<BomNodeDto>> builds = new LinkedHashMap<>();

         for (var layer : result.builds().entrySet()) {
             List<BomNodeDto> convertedNodes = new ArrayList<>();

             for (BomNode node : layer.getValue()) {
                 convertedNodes.add(BomNodeDto.from(node));
             }

             builds.put(layer.getKey(), convertedNodes);
         }

         return new BomResponse(builds, result.shoppingList());
    }
}
