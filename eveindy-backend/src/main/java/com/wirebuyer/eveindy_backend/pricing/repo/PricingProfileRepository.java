package com.wirebuyer.eveindy_backend.pricing.repo;

import com.wirebuyer.eveindy_backend.pricing.entity.PricingProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PricingProfileRepository extends JpaRepository<PricingProfileEntity, UUID> {

    List<PricingProfileEntity> findAllByUser_IdOrderByNameAsc(long userId);

    Optional<PricingProfileEntity> findByIdAndUser_Id(UUID id, long userId);

    boolean existsByUser_IdAndName(long userId, String name);

    boolean existsByUser_IdAndNameAndIdNot(long userId, String name, UUID id);
}
