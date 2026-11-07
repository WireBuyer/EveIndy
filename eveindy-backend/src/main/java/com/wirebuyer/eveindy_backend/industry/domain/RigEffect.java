package com.wirebuyer.eveindy_backend.industry.domain;

public record RigEffect(
        int rigTypeID,
        int activityID,
        String bonusType,
        int productGroupID,
        int metaGroupID
) {}
