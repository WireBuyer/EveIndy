package com.wirebuyer.eveindy_backend.bom.model;

// Root prints with settings, including runs 
public record ProductionPrint(int blueprintID, int me, int te, int runs, int prints) {

    public ProductionPrint {
        if (me < 0 || me > 10) {
            throw new IllegalArgumentException("Material efficiency must be between 0 and 10 inclusive");
        }
        if (te < 0 || te > 20 || te % 2 != 0) {
            throw new IllegalArgumentException("Time efficiency must be even and between 0 and 20 inclusive");
        }
        if (runs < 1) {
            throw new IllegalArgumentException("Requested runs must be positive");
        }
        if (prints < 1) {
            throw new IllegalArgumentException("Requested prints must be positive");
        }
    }
}
