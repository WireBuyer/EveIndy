package com.wirebuyer.eveindy_backend.pricing;

import com.wirebuyer.eveindy_backend.market.MarketHub;
import com.wirebuyer.eveindy_backend.market.PriceSource;
import com.wirebuyer.eveindy_backend.pricing.entity.PricingProfileEntity;

// Hub and price sources used to price a plan.
public record PricingSettings(MarketHub hub, PriceSource purchaseSource, PriceSource saleSource) {

    // used when a plan has no pricing profile: buy at Jita sell, sell at Jita sell
    public static final PricingSettings DEFAULT =
            new PricingSettings(MarketHub.JITA, PriceSource.SELL, PriceSource.SELL);

    public static PricingSettings from(PricingProfileEntity profile) {
        return profile == null ? DEFAULT : new PricingSettings(profile.getMarketHub(),
                profile.getDefaultPurchasePriceSource(), profile.getDefaultSalePriceSource());
    }
}
