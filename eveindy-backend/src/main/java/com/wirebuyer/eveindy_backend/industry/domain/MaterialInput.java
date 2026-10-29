package com.wirebuyer.eveindy_backend.industry.domain;

public record MaterialInput(
        int blueprintID,
        int activityID,
        int materialTypeID,
        String materialName,
        int groupID,
        long baseQuantity
) {}
