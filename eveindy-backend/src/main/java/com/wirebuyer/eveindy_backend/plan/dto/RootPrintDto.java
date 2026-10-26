package com.wirebuyer.eveindy_backend.plan.dto;

public record RootPrintDto(
        int blueprintID,
        String blueprintName,
        int me,
        int te,
        int runs,
        int prints
) {}
