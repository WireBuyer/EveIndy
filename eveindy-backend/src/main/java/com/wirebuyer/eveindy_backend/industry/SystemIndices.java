package com.wirebuyer.eveindy_backend.industry;

import com.wirebuyer.eveindy_backend.DataNotLoadedException;
import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

// ESI system cost indices per system and activity, held in memory. Filled by the esi package.
@Component
public class SystemIndices {

    // volatile so readers see a new map as soon as it is swapped in, never a half-built one
    private volatile Map<Integer, Map<Activity, Double>> indices = Map.of();

    // Returns null when ESI has no index for the system and activity. No indices loaded at all throws.
    public Double get(int systemID, Activity activity) {
        Map<Integer, Map<Activity, Double>> current = indices;
        if (current.isEmpty()) {
            throw new DataNotLoadedException("System indices are not loaded yet");
        }
        return current.getOrDefault(systemID, Map.of()).get(activity);
    }

    public void replace(Map<Integer, Map<Activity, Double>> newIndices) {
        Map<Integer, Map<Activity, Double>> copy = new HashMap<>();
        newIndices.forEach((systemID, activities) -> copy.put(systemID, Map.copyOf(activities)));
        this.indices = Map.copyOf(copy);
    }
}
