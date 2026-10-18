package com.wirebuyer.eveindy_backend.bom.dto;

import com.wirebuyer.eveindy_backend.bom.BomNode;
import com.wirebuyer.eveindy_backend.bom.domain.PrintMetadata;

// Calculated build fields exposed to the frontend.
public record BomNodeDto(
        int blueprintID,
        int productID,
        int activityID,
        String blueprintName,
        String productName,
        int prints,
        int me,
        int te,
        long runs,
        long requiredQuantity,
        long producedQuantity,
        long timePerPrint
) {
    public static BomNodeDto from(BomNode node) {
        PrintMetadata metadata = node.metadata();
        return new BomNodeDto(
                metadata.blueprintID(),
                metadata.productID(),
                metadata.activityID(),
                metadata.blueprintName(),
                metadata.productName(),
                node.prints(),
                node.me(),
                node.te(),
                node.runs(),
                node.requiredQuantity(),
                node.producedQuantity(),
                node.timePerPrint());
    }
}
