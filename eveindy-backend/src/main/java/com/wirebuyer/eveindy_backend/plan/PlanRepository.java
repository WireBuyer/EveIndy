package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlanRepository extends JpaRepository<PlanEntity, UUID> {

    List<PlanEntity> findAllByUser_IdOrderByNameAsc(long userId);

    Optional<PlanEntity> findByIdAndUser_Id(UUID id, long userId);
}
