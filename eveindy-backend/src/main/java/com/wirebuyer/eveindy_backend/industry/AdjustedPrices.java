package com.wirebuyer.eveindy_backend.industry;

import com.wirebuyer.eveindy_backend.DataNotLoadedException;
import org.springframework.stereotype.Component;

import java.util.Map;

// ESI adjusted prices per type, held in memory. Filled by the esi package.
@Component
public class AdjustedPrices {

    // volatile so readers see a new map as soon as it is swapped in, never a half-built one
    private volatile Map<Integer, Double> prices = Map.of();

    // A type missing from loaded prices is 0. No prices loaded at all would make every fee 0, so that throws.
    public double get(int typeID) {
        Map<Integer, Double> current = prices;
        if (current.isEmpty()) {
            throw new DataNotLoadedException("Adjusted prices are not loaded yet");
        }
        return current.getOrDefault(typeID, 0.0);
    }

    public void replace(Map<Integer, Double> newPrices) {
        this.prices = Map.copyOf(newPrices);
    }
}
