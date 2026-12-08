package com.wirebuyer.eveindy_backend.esi;

import com.wirebuyer.eveindy_backend.esi.dto.EsiResponse;
import com.wirebuyer.eveindy_backend.esi.dto.MarketOrder;
import com.wirebuyer.eveindy_backend.pricing.MarketHub;
import com.wirebuyer.eveindy_backend.pricing.domain.MarketPrice;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

// Reduces each hub region's ESI market orders to the best buy and sell price per type at the hub station.
@Component
public class MarketPriceFetcher {

    private final EsiClient esiClient;

    public MarketPriceFetcher(EsiClient esiClient) {
        this.esiClient = esiClient;
    }

    // All hubs or nothing: any failure throws, so a file never mixes old and new hubs.
    public EsiResponse<Map<MarketHub, Map<Integer, MarketPrice>>> fetchPrices() {
        Map<MarketHub, Map<Integer, MarketPrice>> prices = new EnumMap<>(MarketHub.class);
        // the data is only fully expired once every hub's data has expired
        Instant expires = Instant.MIN;
        for (MarketHub hub : MarketHub.values()) {
            EsiResponse<List<MarketOrder>> response = esiClient.getMarketOrders(hub.getRegionID());
            prices.put(hub, reduce(hub, response.body()));
            if (response.expires().isAfter(expires)) {
                expires = response.expires();
            }
        }
        return new EsiResponse<>(prices, expires);
    }

    private static Map<Integer, MarketPrice> reduce(MarketHub hub, Iterable<MarketOrder> orders) {
        Map<Integer, Double> maxBuy = new HashMap<>();
        Map<Integer, Double> minSell = new HashMap<>();
        for (MarketOrder order : orders) {
            if (order.locationID() != hub.getStationID()) {
                continue;
            }
            if (order.isBuyOrder()) {
                maxBuy.merge(order.typeID(), order.price(), Math::max);
            } else {
                minSell.merge(order.typeID(), order.price(), Math::min);
            }
        }

        // sorted so the written file is easy to read and diff
        Set<Integer> typeIDs = new TreeSet<>(maxBuy.keySet());
        typeIDs.addAll(minSell.keySet());
        Map<Integer, MarketPrice> prices = new LinkedHashMap<>();
        for (int typeID : typeIDs) {
            prices.put(typeID, new MarketPrice(maxBuy.get(typeID), minSell.get(typeID)));
        }
        return prices;
    }
}
