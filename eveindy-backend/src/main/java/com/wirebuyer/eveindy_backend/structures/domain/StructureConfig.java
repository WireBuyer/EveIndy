package com.wirebuyer.eveindy_backend.structures.domain;

import java.util.Set;

import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;

public record StructureConfig(
    int structureTypeID,
    Integer systemID, // null when the user didn't set one
    double taxRate,
    Set<Integer> rigTypeIDs
) {
    public static StructureConfig from(StructureEntity structureEntity) {
        return new StructureConfig(
            structureEntity.getStructureTypeID(),
            structureEntity.getSystemID(),
            structureEntity.getTaxRate(),
            Set.copyOf(structureEntity.getRigTypeIDs())
        );
    }
}
