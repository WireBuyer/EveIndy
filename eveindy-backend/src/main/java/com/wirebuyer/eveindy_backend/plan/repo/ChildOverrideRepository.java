package com.wirebuyer.eveindy_backend.plan.repo;

import com.wirebuyer.eveindy_backend.plan.entity.ChildOverrideEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ChildOverrideRepository extends JpaRepository<ChildOverrideEntity, UUID> {
    List<ChildOverrideEntity> findAllByPlan_IdAndBlueprintIDIn(
            UUID planId, Collection<Integer> blueprintIds);

    @Modifying
    @Query("""
            DELETE FROM ChildOverrideEntity c
            WHERE c.plan.id = :planId
              AND c.blueprintID IN :blueprintIds
            """)
    void deleteBlueprints(@Param("planId") UUID planId,
                          @Param("blueprintIds") Set<Integer> blueprintIds);
}
