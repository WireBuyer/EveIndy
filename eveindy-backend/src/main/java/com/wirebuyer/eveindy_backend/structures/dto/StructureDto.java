package com.wirebuyer.eveindy_backend.structures.dto;

import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;

import java.util.Set;
import java.util.UUID;

public record StructureDto(
        UUID id,
        String name,
        String structureName,
        String systemName,
        double taxRate,
        Set<String> rigNames
) {
    public static StructureDto from(StructureEntity structureProfile, String structureName, String systemName,
                                    Set<String> rigNames) {
        return new StructureDto(structureProfile.getId(), structureProfile.getName(),
                structureName, systemName, structureProfile.getTaxRate(), Set.copyOf(rigNames));
    }
}
