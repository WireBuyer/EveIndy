package com.wirebuyer.eveindy_backend.pricing;

import com.wirebuyer.eveindy_backend.DataNotLoadedException;
import com.wirebuyer.eveindy_backend.pricing.domain.MarketPrice;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

// Market prices per hub, held in memory. Filled by the esi package.
@Component
public class MarketPrices {

    // volatile so readers see a new map as soon as it is swapped in, never a half-built one
    private volatile Map<MarketHub, Map<Integer, MarketPrice>> prices = Map.of();

    // Returns null when the hub has no orders for the type on that side. Not 0, since no orders means an
    // unknown price, not a free item. No prices loaded at all throws, so it isn't mistaken for no orders.
    public Double getPrice(int typeID, MarketHub hub, PriceSource source) {
        Map<MarketHub, Map<Integer, MarketPrice>> current = prices;
        if (current.isEmpty()) {
            throw new DataNotLoadedException("Market prices are not loaded yet");
        }
        MarketPrice price = current.getOrDefault(hub, Map.of()).get(typeID);
        return price == null ? null : price.get(source);
    }

    public void replace(Map<MarketHub, Map<Integer, MarketPrice>> newPrices) {
        Map<MarketHub, Map<Integer, MarketPrice>> copy = new HashMap<>();
        newPrices.forEach((hub, hubPrices) -> copy.put(hub, Map.copyOf(hubPrices)));
        this.prices = Map.copyOf(copy);
    }
}
