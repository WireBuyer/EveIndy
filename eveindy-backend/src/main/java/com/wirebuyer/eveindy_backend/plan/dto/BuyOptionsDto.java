package com.wirebuyer.eveindy_backend.plan.dto;

import java.util.List;
import java.util.Map;

// Both build/buy views, each grouped by depth.
// full: every print in the tree. pruned: hides prints only reachable through prints marked as buy.
public record BuyOptionsDto(
        Map<Integer, List<BuyOptionDto>> full,
        Map<Integer, List<BuyOptionDto>> pruned
) {}
