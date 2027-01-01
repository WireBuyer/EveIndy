package com.wirebuyer.eveindy_backend.industry.domain;

public record PrintMetadata(
        int blueprintID,
        int productID,
        int productGroupID,
        int productCategoryID,
        Activity activity,
        String blueprintName,
        String productName,
        // packaged m3 of one product unit
        double productVolume,
        long outputPerRun,
        long activityTime,
        // base seconds, the same for ME and TE; null when the blueprint can't be researched
        Long researchTime
) {}
