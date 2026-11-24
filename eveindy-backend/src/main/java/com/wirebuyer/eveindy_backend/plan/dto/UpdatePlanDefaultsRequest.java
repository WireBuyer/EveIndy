package com.wirebuyer.eveindy_backend.plan.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;

import java.util.UUID;

// full replace: every field is always sent, and null clears that setting
public record UpdatePlanDefaultsRequest(
        UUID defaultManufacturingStructureId,
        UUID defaultReactionStructureId,
        UUID pricingProfileId
) {
    // reject unknown JSON fields (400) instead of silently ignoring them, so typos don't become nulls
    @JsonAnySetter
    public void rejectUnknownProperty(String property, Object value) {
        throw new IllegalArgumentException("Unknown plan defaults property: " + property);
    }
}
