package com.wirebuyer.eveindy_backend.plan.dto;

import java.util.UUID;

public record UpdateDefaultStructuresRequest(
        UUID defaultManufacturingStructureId,
        UUID defaultReactionStructureId
) {}
