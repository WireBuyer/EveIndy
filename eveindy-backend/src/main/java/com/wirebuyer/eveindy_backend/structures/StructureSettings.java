package com.wirebuyer.eveindy_backend.structures;

public record StructureSettings(
        int systemID,
        double taxRate,
        double materialModifier,
        double timeModifier,
        double costModifier
) {}
