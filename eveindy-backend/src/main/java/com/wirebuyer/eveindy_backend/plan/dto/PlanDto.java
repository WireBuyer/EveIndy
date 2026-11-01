package com.wirebuyer.eveindy_backend.plan.dto;

import java.util.List;

public record PlanDto(
        List<RootPrintDto> rootPrints
        // , StructuresDto structures
) {}
