package com.wirebuyer.eveindy_backend.pricing.domain;

import com.wirebuyer.eveindy_backend.pricing.PriceSource;

// Highest buy order and lowest sell order at a hub. Either side is null when the hub has no orders on that side.
public record MarketPrice(Double buy, Double sell) {

    // Returns null when the requested side has no orders. Split needs both sides.
    public Double get(PriceSource source) {
        return switch (source) {
            case BUY -> buy;
            case SELL -> sell;
            case SPLIT -> buy == null || sell == null ? null : (buy + sell) / 2;
        };
    }
}
