package com.wirebuyer.eveindy_backend.plan.repo;

import com.wirebuyer.eveindy_backend.plan.entity.BuyPrintEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface BuyPrintRepository extends JpaRepository<BuyPrintEntity, UUID> {
    List<BuyPrintEntity> findAllByPlan_Id(UUID planId);

    List<BuyPrintEntity> findAllByPlan_IdAndBlueprintIDIn(
            UUID planId, Collection<Integer> blueprintIds);

    @Modifying
    @Query("""
            DELETE FROM BuyPrintEntity b
            WHERE b.plan.id = :planId
              AND b.blueprintID IN :blueprintIds
            """)
    void deleteBlueprints(@Param("planId") UUID planId,
                          @Param("blueprintIds") Set<Integer> blueprintIds);
}
