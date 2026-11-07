package com.wirebuyer.eveindy_backend.structures;

import com.wirebuyer.eveindy_backend.structures.dto.StructureListDto;
import com.wirebuyer.eveindy_backend.structures.dto.StructureDto;
import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;
import com.wirebuyer.eveindy_backend.structures.repo.StructureRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
@Transactional(readOnly = true)
public class StructureService {
    private final StructureRepository structureRepository;

    public StructureService(StructureRepository structureRepository) {
        this.structureRepository = structureRepository;
    }

    public List<StructureListDto> getStructures(long userId) {
        return structureRepository.findAllByUser_IdOrderByNameAsc(userId).stream()
                .map(structure -> new StructureListDto(structure.getId(), structure.getName()))
                .toList();
    }

    public Map<UUID, StructureEntity> findOwnedStructures(long userId, Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        var distinctIds = new HashSet<>(ids);
        return toOwnedStructureMap(distinctIds,
                structureRepository.findAllByUser_IdAndIdIn(userId, distinctIds));
    }

    public Map<UUID, StructureEntity> getStructuresWithRigs(long userId, Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        var distinctIds = new HashSet<>(ids);
        return toOwnedStructureMap(distinctIds,
                structureRepository.findAllWithRigsByUser_IdAndIdIn(userId, distinctIds));
    }

    public StructureDto getStructure(long userId, UUID structureId) {
        return StructureDto.from(getStructuresWithRigs(userId, Set.of(structureId)).get(structureId));
    }

    @Transactional
    public void updateRigs(long userId, UUID structureId, Set<Integer> requestedRigIDs) {
        StructureEntity structure = structureRepository.findLockedByIdAndUser_Id(structureId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Structure not found"));
        if (requestedRigIDs.size() > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A structure can have at most 3 rigs");
        }
        Set<Integer> rigs = structure.getRigTypeIDs();
        rigs.retainAll(requestedRigIDs);
        rigs.addAll(requestedRigIDs);
    }

    private Map<UUID, StructureEntity> toOwnedStructureMap(Set<UUID> requestedIds,
                                                          List<StructureEntity> ownedStructures) {
        Map<UUID, StructureEntity> structures = new HashMap<>();
        for (StructureEntity structure : ownedStructures) {
            structures.put(structure.getId(), structure);
        }
        if (structures.size() != requestedIds.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Structure not found");
        }
        return structures;
    }
}
