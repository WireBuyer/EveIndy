package com.wirebuyer.eveindy_backend.bom.domain;

import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;

public record BomNode(
        PrintMetadata metadata,
        int me,
        int te,
        long runs,
        int prints,
        long requiredQuantity,
        long producedQuantity,
        long timePerPrint
) {}
