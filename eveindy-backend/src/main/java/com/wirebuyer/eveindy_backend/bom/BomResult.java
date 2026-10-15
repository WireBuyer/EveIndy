package com.wirebuyer.eveindy_backend.bom;

import java.util.List;
import java.util.Map;

// Builds grouped by depth, plus materials to buy.
public record BomResult(
        Map<Integer, List<BomNode>> builds,
        List<MaterialTotal> shoppingList
) {}
