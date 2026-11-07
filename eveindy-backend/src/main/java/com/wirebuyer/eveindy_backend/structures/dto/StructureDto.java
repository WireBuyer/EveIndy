package com.wirebuyer.eveindy_backend.structures.dto;

import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;

import java.util.Set;
import java.util.UUID;

public record StructureDto(
        UUID id,
        String name,
        int structureTypeID,
        String security,
        int systemID,
        double taxRate,
        Set<Integer> rigTypeIDs
) {
    public static StructureDto from(StructureEntity structure) {
        return new StructureDto(structure.getId(), structure.getName(), structure.getStructureTypeID(),
                structure.getSecurity(), structure.getSystemID(), structure.getTaxRate(),
                Set.copyOf(structure.getRigTypeIDs()));
    }
}
