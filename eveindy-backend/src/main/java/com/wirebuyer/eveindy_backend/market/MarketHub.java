package com.wirebuyer.eveindy_backend.market;

import com.wirebuyer.eveindy_backend.industry.domain.SolarSystems;

// Trade hubs with market prices. To add a hub, add an entry with its region, solar system and station IDs.
// The ESI market refresh fetches every hub here: all pages of the region (about 2 tokens per page), keeping
// only orders at the hub's station. A new hub has no prices until the next scheduled market refresh. Two hubs in the same region fetch that region twice.
// Pricing profiles save hubs by name, so don't rename or remove an entry that profiles may use.
public enum MarketHub {
    // 10000002, The Forge
    // 60003760, Jita IV - Moon 4 - Caldari Navy Assembly Plant
    JITA(10000002, SolarSystems.JITA, 60003760),
    // 10000043, Domain
    // 60008494, Amarr VIII (Oris) - Emperor Family Academy
    AMARR(10000043, SolarSystems.AMARR, 60008494);

    private final int regionID;
    private final int systemID;
    private final int stationID;

    MarketHub(int regionID, int systemID, int stationID) {
        this.regionID = regionID;
        this.systemID = systemID;
        this.stationID = stationID;
    }

    public int getRegionID() {
        return regionID;
    }

    public int getSystemID() {
        return systemID;
    }

    public int getStationID() {
        return stationID;
    }
}
