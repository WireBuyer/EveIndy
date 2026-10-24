package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RootPrintRepository extends JpaRepository<RootPrintEntity, UUID> {

    Optional<RootPrintEntity> findByPlan_IdAndBlueprintID(UUID planId, int blueprintID);
}
