package com.wirebuyer.eveindy_backend.pricing;

import com.wirebuyer.eveindy_backend.pricing.dto.PricingProfileDto;
import com.wirebuyer.eveindy_backend.pricing.dto.SavePricingProfileRequest;
import com.wirebuyer.eveindy_backend.pricing.entity.PricingProfileEntity;
import com.wirebuyer.eveindy_backend.pricing.repo.PricingProfileRepository;
import com.wirebuyer.eveindy_backend.security.repo.EveUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class PricingProfileService {
    private final PricingProfileRepository pricingProfileRepository;
    private final EveUserRepository eveUserRepository;

    public PricingProfileService(PricingProfileRepository pricingProfileRepository,
                                 EveUserRepository eveUserRepository) {
        this.pricingProfileRepository = pricingProfileRepository;
        this.eveUserRepository = eveUserRepository;
    }

    public List<PricingProfileDto> getPricingProfiles(long userId) {
        return pricingProfileRepository.findAllByUser_IdOrderByNameAsc(userId).stream()
                .map(PricingProfileDto::from)
                .toList();
    }

    public PricingProfileDto getPricingProfile(long userId, UUID pricingProfileId) {
        return PricingProfileDto.from(getOwnedPricingProfile(userId, pricingProfileId));
    }

    @Transactional
    public PricingProfileDto createPricingProfile(long userId, SavePricingProfileRequest saveRequest) {
        if (pricingProfileRepository.existsByUser_IdAndName(userId, saveRequest.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A pricing profile with this name already exists");
        }
        PricingProfileEntity pricingProfile = new PricingProfileEntity(eveUserRepository.getReferenceById(userId));
        pricingProfile.setName(saveRequest.name());
        pricingProfile.setMarketHub(saveRequest.marketHub());
        pricingProfile.setDefaultPurchasePriceSource(saveRequest.defaultPurchasePriceSource());
        pricingProfile.setDefaultSalePriceSource(saveRequest.defaultSalePriceSource());
        return PricingProfileDto.from(pricingProfileRepository.saveAndFlush(pricingProfile));
    }

    @Transactional
    public PricingProfileDto updatePricingProfile(long userId, UUID pricingProfileId,
                                                 SavePricingProfileRequest saveRequest) {
        PricingProfileEntity pricingProfile = getOwnedPricingProfile(userId, pricingProfileId);
        if (pricingProfileRepository.existsByUser_IdAndNameAndIdNot(userId, saveRequest.name(),
                pricingProfileId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A pricing profile with this name already exists");
        }
        pricingProfile.setName(saveRequest.name());
        pricingProfile.setMarketHub(saveRequest.marketHub());
        pricingProfile.setDefaultPurchasePriceSource(saveRequest.defaultPurchasePriceSource());
        pricingProfile.setDefaultSalePriceSource(saveRequest.defaultSalePriceSource());
        return PricingProfileDto.from(pricingProfileRepository.saveAndFlush(pricingProfile));
    }

    @Transactional
    public void deletePricingProfile(long userId, UUID pricingProfileId) {
        pricingProfileRepository.delete(getOwnedPricingProfile(userId, pricingProfileId));
    }

    public PricingProfileEntity getOwnedPricingProfile(long userId, UUID pricingProfileId) {
        return pricingProfileRepository.findByIdAndUser_Id(pricingProfileId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pricing profile not found"));
    }
}
