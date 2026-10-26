package com.wirebuyer.eveindy_backend.plan.dto;

import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;

import java.util.UUID;

public record PlanListDto(UUID id, String name, String description) {

    public static PlanListDto from(PlanEntity plan) {
        return new PlanListDto(plan.getId(), plan.getName(), plan.getDescription());
    }
}
