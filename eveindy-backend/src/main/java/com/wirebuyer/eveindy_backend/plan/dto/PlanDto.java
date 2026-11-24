package com.wirebuyer.eveindy_backend.plan.dto;

import java.util.List;
import java.util.UUID;

public record PlanDto(
        List<RootPrintDto> rootPrints,
        UUID defaultManufacturingStructureId,
        UUID defaultReactionStructureId,
        UUID pricingProfileId
) {}
