package com.wirebuyer.eveindy_backend.pricing;

public enum MarketHub {
    JITA(30000142),
    AMARR(30002187);

    private final int systemID;

    MarketHub(int systemID) {
        this.systemID = systemID;
    }

    public int getSystemID() {
        return systemID;
    }
}
