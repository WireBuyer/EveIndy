package com.wirebuyer.eveindy_backend.bom.model;

/** Production settings for a blueprint, used by both roots and discovered components. */
public class ProductionPrint {

    private final int blueprintID;
    // Roots currently keep the default; component runs are calculated from combined parent demand.
    private long runs = 1;

    public ProductionPrint(int blueprintID) {
        this.blueprintID = blueprintID;
    }

    public int getBlueprintID() {
        return blueprintID;
    }

    public long getRuns() {
        return runs;
    }

    public void setRuns(long runs) {
        if (runs < 1) {
            throw new IllegalArgumentException("Runs must be positive");
        }
        this.runs = runs;
    }
}
