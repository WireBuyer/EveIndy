package com.wirebuyer.eveindy_backend.bom;

public record MaterialInput(
        int blueprintID,
        int activityID,
        int materialTypeID,
        String materialName,
        int groupID,
        long baseQuantity
) {}
