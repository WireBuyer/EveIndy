package com.wirebuyer.eveindy_backend.bom.dto;

import com.wirebuyer.eveindy_backend.bom.domain.BomResult;
import com.wirebuyer.eveindy_backend.bom.domain.MaterialTotal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// API response with builds grouped by depth and a shopping list.
public record BomResultDto(
        Map<Integer, List<BomNodeDto>> builds,
        List<MaterialTotal> shoppingList,
        double totalFee,
        Map<Integer, Double> prices
) {
    public static BomResultDto from(BomResult result) {
        Map<Integer, List<BomNodeDto>> builds = new LinkedHashMap<>();

        for (var layer : result.builds().entrySet()) {
            var nodes = layer.getValue().stream()
                    .map(BomNodeDto::from)
                    .toList();
            builds.put(layer.getKey(), nodes);
        }

        return new BomResultDto(builds, result.shoppingList(), result.totalFee(), result.prices());
    }
}
