package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;

import java.util.Map;
import java.util.UUID;

public record StructureAssignments(
        StructureEntity defaultManufacturingStructure,
        StructureEntity defaultReactionStructure,
        Map<Integer, StructureEntity> overrides
) {
    public StructureAssignments {
        overrides = Map.copyOf(overrides);
    }

    public StructureEntity getStructure(int blueprintID, Activity activity) {
        StructureEntity override = overrides.get(blueprintID);
        if (override != null) {
            return override;
        }
        return switch (activity) {
            case MANUFACTURING -> defaultManufacturingStructure;
            case REACTION -> defaultReactionStructure;
            // TODO: make this throw later
            default -> null;
        };
    }

    public UUID overrideIdFor(int blueprintID) {
        StructureEntity override = overrides.get(blueprintID);
        return override == null ? null : override.getId();
    }
}
