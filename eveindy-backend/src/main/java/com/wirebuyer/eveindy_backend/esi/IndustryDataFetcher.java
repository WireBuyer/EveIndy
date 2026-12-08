package com.wirebuyer.eveindy_backend.esi;

import com.wirebuyer.eveindy_backend.esi.dto.AdjustedPrice;
import com.wirebuyer.eveindy_backend.esi.dto.EsiResponse;
import com.wirebuyer.eveindy_backend.esi.dto.IndustrySystem;
import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// Converts ESI industry data into the maps the industry package uses.
@Component
public class IndustryDataFetcher {

    private final EsiClient esiClient;

    public IndustryDataFetcher(EsiClient esiClient) {
        this.esiClient = esiClient;
    }

    // type ID -> adjusted price
    public EsiResponse<Map<Integer, Double>> fetchAdjustedPrices() {
        EsiResponse<List<AdjustedPrice>> response = esiClient.getAdjustedPrices();
        Map<Integer, Double> prices = new TreeMap<>();
        for (AdjustedPrice price : response.body()) {
            prices.put(price.typeID(), price.adjustedPrice());
        }
        return new EsiResponse<>(prices, response.expires());
    }

    // system ID -> activity -> cost index
    public EsiResponse<Map<Integer, Map<Activity, Double>>> fetchSystemIndices() {
        EsiResponse<List<IndustrySystem>> response = esiClient.getSystemIndices();
        Map<Integer, Map<Activity, Double>> indices = new TreeMap<>();
        for (IndustrySystem system : response.body()) {
            Map<Activity, Double> activities = new EnumMap<>(Activity.class);
            for (IndustrySystem.CostIndex costIndex : system.costIndices()) {
                Activity activity = toActivity(costIndex.activity());
                // TODO: consider adding an error logger here. leaving this todo for now but remove if stable
                // skip activities ESI adds later, so one new name doesn't fail the whole refresh
                if (activity != null) {
                    activities.put(activity, costIndex.costIndex());
                }
            }
            indices.put(system.solarSystemID(), activities);
        }
        return new EsiResponse<>(indices, response.expires());
    }

    // null for an activity this app doesn't know
    private static Activity toActivity(String esiName) {
        return switch (esiName) {
            case "manufacturing" -> Activity.MANUFACTURING;
            case "researching_time_efficiency" -> Activity.RESEARCH_TIME;
            case "researching_material_efficiency" -> Activity.RESEARCH_MATERIAL;
            case "copying" -> Activity.COPYING;
            case "invention" -> Activity.INVENTION;
            case "reaction" -> Activity.REACTION;
            default -> null;
        };
    }
}
