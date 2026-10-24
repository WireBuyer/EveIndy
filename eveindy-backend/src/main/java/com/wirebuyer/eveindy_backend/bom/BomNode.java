package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.domain.PrintMetadata;

// Calculated build with its effective settings and quantities.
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
