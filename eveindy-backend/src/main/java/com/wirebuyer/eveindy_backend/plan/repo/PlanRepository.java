package com.wirebuyer.eveindy_backend.plan.repo;

import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlanRepository extends JpaRepository<PlanEntity, UUID> {

    List<PlanEntity> findAllByUser_IdOrderByNameAsc(long userId);

    Optional<PlanEntity> findByIdAndUser_Id(UUID id, long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PlanEntity> findLockedByIdAndUser_Id(UUID id, long userId);
}
