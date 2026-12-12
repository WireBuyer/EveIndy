package com.wirebuyer.eveindy_backend.industry.domain;

public record MaterialInput(
        int blueprintID,
        Activity activity,
        int materialTypeID,
        String materialName,
        int groupID,
        // packaged m3 of one material unit
        double volume,
        long baseQuantity
) {}
