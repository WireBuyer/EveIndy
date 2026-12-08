package com.wirebuyer.eveindy_backend.esi.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AdjustedPrice(
        @JsonProperty("type_id") int typeID,
        @JsonProperty("adjusted_price") double adjustedPrice
) {}
