package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.structures.domain.StructureConfig;

import java.util.Map;
import java.util.UUID;

public record StructureAssignments(
        StructureConfig defaultManufacturingStructure,
        StructureConfig defaultReactionStructure,
        Map<Integer, StructureOverride> overrides
) {
    public StructureAssignments {
        overrides = Map.copyOf(overrides);
    }

    public StructureConfig getStructure(int blueprintID, Activity activity) {
        StructureOverride override = overrides.get(blueprintID);
        if (override != null) {
            return override.config();
        }
        return switch (activity) {
            case MANUFACTURING -> defaultManufacturingStructure;
            case REACTION -> defaultReactionStructure;
            default -> throw new IllegalArgumentException("Plans have no structure for activity: " + activity);
        };
    }

    public UUID overrideIdFor(int blueprintID) {
        StructureOverride override = overrides.get(blueprintID);
        return override == null ? null : override.structureID();
    }
}
