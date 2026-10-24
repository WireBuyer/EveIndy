package com.wirebuyer.eveindy_backend.plan.dto;

import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;

import java.util.UUID;

public record PlanDto(UUID id, String name, String description) {

    public static PlanDto from(PlanEntity plan) {
        return new PlanDto(plan.getId(), plan.getName(), plan.getDescription());
    }
}
