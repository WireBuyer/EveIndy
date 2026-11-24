package com.wirebuyer.eveindy_backend.pricing.dto;

import com.wirebuyer.eveindy_backend.pricing.MarketHub;
import com.wirebuyer.eveindy_backend.pricing.PriceSource;
import com.wirebuyer.eveindy_backend.pricing.entity.PricingProfileEntity;

import java.util.UUID;

public record PricingProfileDto(
        UUID id,
        String name,
        MarketHub marketHub,
        PriceSource defaultPurchasePriceSource,
        PriceSource defaultSalePriceSource
) {
    public static PricingProfileDto from(PricingProfileEntity pricingProfile) {
        return new PricingProfileDto(pricingProfile.getId(), pricingProfile.getName(),
                pricingProfile.getMarketHub(), pricingProfile.getDefaultPurchasePriceSource(),
                pricingProfile.getDefaultSalePriceSource());
    }
}
