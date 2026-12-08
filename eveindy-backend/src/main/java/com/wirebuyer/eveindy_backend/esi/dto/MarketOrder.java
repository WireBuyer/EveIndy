package com.wirebuyer.eveindy_backend.esi.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

// The fields of an ESI market order that pricing uses.
@JsonIgnoreProperties(ignoreUnknown = true)
public record MarketOrder(
        @JsonProperty("type_id") int typeID,
        @JsonProperty("location_id") long locationID,
        @JsonProperty("is_buy_order") boolean isBuyOrder,
        @JsonProperty("price") double price
) {}
