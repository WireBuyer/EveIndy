package com.wirebuyer.eveindy_backend.structures.repo;

import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StructureRepository extends JpaRepository<StructureEntity, UUID> {
    List<StructureEntity> findAllByUser_IdOrderByNameAsc(long userId);

    List<StructureEntity> findAllByUser_IdAndIdIn(long userId, Collection<UUID> ids);

    @EntityGraph(attributePaths = "rigTypeIDs")
    List<StructureEntity> findAllWithRigsByUser_IdAndIdIn(long userId, Collection<UUID> ids);

    @EntityGraph(attributePaths = "rigTypeIDs")
    Optional<StructureEntity> findWithRigsByIdAndUser_Id(UUID id, long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<StructureEntity> findLockedByIdAndUser_Id(UUID id, long userId);

    boolean existsByUser_IdAndName(long userId, String name);

    boolean existsByUser_IdAndNameAndIdNot(long userId, String name, UUID id);
}
