package com.wirebuyer.eveindy_backend.plan.dto;

import com.wirebuyer.eveindy_backend.industry.domain.Activity;

public record BuyOptionDto(
        int blueprintID,
        String blueprintName,
        Activity activity,
        boolean buy
) {}
