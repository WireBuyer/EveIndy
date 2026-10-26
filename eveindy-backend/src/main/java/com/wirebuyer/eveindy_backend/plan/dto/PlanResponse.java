package com.wirebuyer.eveindy_backend.plan.dto;

import java.util.List;

public record PlanResponse(
        List<RootPrintDto> rootPrints
        // , StructuresDto structures
) {}
