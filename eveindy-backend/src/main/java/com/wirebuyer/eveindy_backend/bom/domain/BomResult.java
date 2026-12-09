package com.wirebuyer.eveindy_backend.bom.domain;

import java.util.List;
import java.util.Map;

// TODO: consider a redesign. any little change in a build config results in the entire thing being sent again, including unchanged prices. 

// Builds grouped by depth, plus materials to buy.
// prices: unit price by type ID for shopping list items and root products, from the plan's pricing
// profile or PricingSettings.DEFAULT. A null value means the hub has no orders for that item.
public record BomResult(
        Map<Integer, List<BomNode>> builds,
        List<MaterialTotal> shoppingList,
        double totalFee,
        Map<Integer, Double> prices
) {}
