package com.wirebuyer.eveindy_backend.bom.dto;

import com.wirebuyer.eveindy_backend.bom.domain.BomNode;
import com.wirebuyer.eveindy_backend.fees.JobFees;
import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;

import java.util.UUID;

// Calculated build fields exposed to the frontend.
public record BomNodeDto(
        int blueprintID,
        int productID,
        Activity activity,
        String blueprintName,
        String productName,
        // packaged m3 of one product unit
        double productVolume,
        int me,
        int te,
        long runs,
        int prints,
        long requiredQuantity,
        long producedQuantity,
        long timePerPrint,
        JobFees fees,
        UUID structureOverrideId
) {
    public static BomNodeDto from(BomNode node) {
        PrintMetadata metadata = node.metadata();
        return new BomNodeDto(
                metadata.blueprintID(),
                metadata.productID(),
                metadata.activity(),
                metadata.blueprintName(),
                metadata.productName(),
                metadata.productVolume(),
                node.me(),
                node.te(),
                node.runs(),
                node.prints(),
                node.requiredQuantity(),
                node.producedQuantity(),
                node.timePerPrint(),
                node.fees(),
                node.structureOverrideId());
    }
}
