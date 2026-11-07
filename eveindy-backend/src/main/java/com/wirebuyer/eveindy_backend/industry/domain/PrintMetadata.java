package com.wirebuyer.eveindy_backend.industry.domain;

public record PrintMetadata(
        int blueprintID,
        int productID,
        int productGroupID,
        int activityID,
        String blueprintName,
        String productName,
        long outputPerRun,
        long activityTime
) {}
