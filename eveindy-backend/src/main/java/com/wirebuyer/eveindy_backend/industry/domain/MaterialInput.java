package com.wirebuyer.eveindy_backend.industry.domain;

public record MaterialInput(
        int blueprintID,
        Activity activity,
        int materialTypeID,
        String materialName,
        int groupID,
        long baseQuantity
) {}
