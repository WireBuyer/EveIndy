package com.wirebuyer.eveindy_backend.pricing.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.wirebuyer.eveindy_backend.pricing.MarketHub;
import com.wirebuyer.eveindy_backend.pricing.PriceSource;
import jakarta.validation.constraints.*;

public record SavePricingProfileRequest(
        @NotBlank @Size(max = 75) String name,
        @NotNull MarketHub marketHub,
        @NotNull PriceSource defaultPurchasePriceSource,
        @NotNull PriceSource defaultSalePriceSource
) {
    // strip once here so validation and every caller see the cleaned name
    public SavePricingProfileRequest {
        name = name == null ? null : name.strip();
    }

    // reject unknown JSON fields (400) instead of silently ignoring them, so typos don't become nulls
    @JsonAnySetter
    public void rejectUnknownProperty(String property, Object value) {
        throw new IllegalArgumentException("Unknown pricing profile property: " + property);
    }
}
