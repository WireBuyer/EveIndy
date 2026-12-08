package com.wirebuyer.eveindy_backend.esi.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record IndustrySystem(
        @JsonProperty("solar_system_id") int solarSystemID,
        @JsonProperty("cost_indices") List<CostIndex> costIndices
) {
    // activity is ESI's name, e.g. "manufacturing"
    public record CostIndex(
            @JsonProperty("activity") String activity,
            @JsonProperty("cost_index") double costIndex
    ) {}
}
