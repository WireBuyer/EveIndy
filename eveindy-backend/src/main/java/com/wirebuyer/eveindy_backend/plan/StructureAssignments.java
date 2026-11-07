package com.wirebuyer.eveindy_backend.plan;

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

    public StructureEntity getStructure(int blueprintID, int activityID) {
        StructureEntity override = overrides.get(blueprintID);
        if (override != null) {
            return override;
        }
        return switch (activityID) {
            case 1 -> defaultManufacturingStructure;
            case 11 -> defaultReactionStructure;
            // TODO: make this throw later
            default -> null;
        };
    }

    public UUID overrideIdFor(int blueprintID) {
        StructureEntity override = overrides.get(blueprintID);
        return override == null ? null : override.getId();
    }
}
