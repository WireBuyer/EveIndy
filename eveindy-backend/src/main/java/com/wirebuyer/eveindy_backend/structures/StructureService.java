package com.wirebuyer.eveindy_backend.structures;

import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.security.repo.EveUserRepository;
import com.wirebuyer.eveindy_backend.structures.dto.SaveStructureRequest;
import com.wirebuyer.eveindy_backend.structures.dto.StructureListDto;
import com.wirebuyer.eveindy_backend.structures.dto.StructureDto;
import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;
import com.wirebuyer.eveindy_backend.structures.repo.StructureRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StructureService {
    private final StructureRepository structureRepository;
    private final EveUserRepository eveUserRepository;
    private final IndustryCatalog industryCatalog;

    public StructureService(StructureRepository structureRepository, EveUserRepository eveUserRepository,
                            IndustryCatalog industryCatalog) {
        this.structureRepository = structureRepository;
        this.eveUserRepository = eveUserRepository;
        this.industryCatalog = industryCatalog;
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
        return toDto(getStructuresWithRigs(userId, Set.of(structureId)).get(structureId));
    }

    @Transactional
    public StructureDto createStructure(long userId, SaveStructureRequest input) {
        StructureEntity structure = new StructureEntity();
        structure.setUser(eveUserRepository.getReferenceById(userId));
        applySettings(structure, input);
        return saveStructure(structure);
    }

    @Transactional
    public StructureDto updateStructure(long userId, UUID structureId, SaveStructureRequest input) {
        StructureEntity structure = findLockedOwnedStructure(userId, structureId);
        applySettings(structure, input);
        return saveStructure(structure);
    }

    @Transactional
    public void deleteStructure(long userId, UUID structureId) {
        structureRepository.delete(findLockedOwnedStructure(userId, structureId));
    }

    @Transactional
    public void updateRigs(long userId, UUID structureId, Set<String> requestedRigNames) {
        replaceRigs(findLockedOwnedStructure(userId, structureId), requestedRigNames);
    }

    private void applySettings(StructureEntity structure, SaveStructureRequest input) {
        int structureTypeID;
        Integer systemID = null;
        try {
            structureTypeID = industryCatalog.structureNameToTypeID(input.structureName());
            if (input.systemName() != null) {
                systemID = industryCatalog.systemIDFromName(input.systemName());
            }
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
        structure.setName(input.name().strip());
        structure.setStructureTypeID(structureTypeID);
        structure.setSystemID(systemID);
        structure.setTaxRate(input.taxRate());
        replaceRigs(structure, input.rigNames());
    }

    private void replaceRigs(StructureEntity structureProfile, Set<String> requestedRigNames) {
        Set<Integer> requestedRigIDs;
        try {
            requestedRigIDs = requestedRigNames.stream()
                    .map(industryCatalog::rigNameToTypeID)
                    .collect(Collectors.toSet());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
        if (requestedRigIDs.size() > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A structure can have at most 3 rigs");
        }
        Set<Integer> rigs = structureProfile.getRigTypeIDs();
        rigs.retainAll(requestedRigIDs);
        rigs.addAll(requestedRigIDs);
    }

    private StructureEntity findLockedOwnedStructure(long userId, UUID structureId) {
        return structureRepository.findLockedByIdAndUser_Id(structureId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Structure not found"));
    }

    private StructureDto saveStructure(StructureEntity structure) {
        try {
            return toDto(structureRepository.saveAndFlush(structure));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getMostSpecificCause() instanceof SQLException sqlException
                    && "23505".equals(sqlException.getSQLState())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A structure with this name already exists", exception);
            }
            throw exception;
        }
    }

    private StructureDto toDto(StructureEntity structureProfile) {
        Set<String> rigNames = structureProfile.getRigTypeIDs().stream()
                .map(industryCatalog::getRigName)
                .collect(Collectors.toUnmodifiableSet());
        return StructureDto.from(structureProfile,
                industryCatalog.getStructureName(structureProfile.getStructureTypeID()),
                structureProfile.getSystemID() == null ? null : industryCatalog.getSystemName(structureProfile.getSystemID()),
                rigNames);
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
