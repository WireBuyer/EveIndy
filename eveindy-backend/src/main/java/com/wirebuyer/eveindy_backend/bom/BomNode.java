package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.domain.PrintMetadata;

// Calculated build with its effective settings and quantities.
public record BomNode(
        PrintMetadata metadata,
        int prints,
        int me,
        int te,
        long runs,
        long requiredQuantity,
        long producedQuantity,
        long timePerPrint
) {}
