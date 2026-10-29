package com.wirebuyer.eveindy_backend.bom.dto;

import com.wirebuyer.eveindy_backend.bom.domain.BomNode;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;

// Calculated build fields exposed to the frontend.
public record BomNodeDto(
        int blueprintID,
        int productID,
        int activityID,
        String blueprintName,
        String productName,
        int me,
        int te,
        long runs,
        int prints,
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
                node.me(),
                node.te(),
                node.runs(),
                node.prints(),
                node.requiredQuantity(),
                node.producedQuantity(),
                node.timePerPrint());
    }
}
