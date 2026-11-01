package com.wirebuyer.eveindy_backend.plan.dto;

public record BuyOptionDto(
        int blueprintID,
        String blueprintName,
        boolean buy
) {}
