package com.wirebuyer.eveindy_backend.pricing;

import com.wirebuyer.eveindy_backend.pricing.dto.PricingProfileDto;
import com.wirebuyer.eveindy_backend.pricing.dto.SavePricingProfileRequest;
import com.wirebuyer.eveindy_backend.security.EveOAuth2User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pricing-profiles")
public class PricingProfileController {
    private final PricingProfileService pricingProfileService;

    public PricingProfileController(PricingProfileService pricingProfileService) {
        this.pricingProfileService = pricingProfileService;
    }

    // List the authenticated user's pricing profiles.
    @GetMapping("")
    public List<PricingProfileDto> getPricingProfiles(@AuthenticationPrincipal EveOAuth2User principal) {
        return pricingProfileService.getPricingProfiles(userId(principal));
    }

    // Create a pricing profile for the authenticated user.
    @PostMapping("")
    @ResponseStatus(HttpStatus.CREATED)
    public PricingProfileDto createPricingProfile(@AuthenticationPrincipal EveOAuth2User principal,
                                                  @Valid @RequestBody SavePricingProfileRequest saveRequest) {
        return pricingProfileService.createPricingProfile(userId(principal), saveRequest);
    }

    // Get an owned pricing profile's settings.
    @GetMapping("/{pricingProfileId}")
    public PricingProfileDto getPricingProfile(@AuthenticationPrincipal EveOAuth2User principal,
                                               @PathVariable UUID pricingProfileId) {
        return pricingProfileService.getPricingProfile(userId(principal), pricingProfileId);
    }

    // Update an owned pricing profile's settings.
    // TODO: consider making this a PATCH
    @PutMapping("/{pricingProfileId}")
    public PricingProfileDto updatePricingProfile(@AuthenticationPrincipal EveOAuth2User principal,
                                                  @PathVariable UUID pricingProfileId,
                                                  @Valid @RequestBody SavePricingProfileRequest saveRequest) {
        return pricingProfileService.updatePricingProfile(userId(principal), pricingProfileId, saveRequest);
    }

    // Delete an owned pricing profile.
    @DeleteMapping("/{pricingProfileId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePricingProfile(@AuthenticationPrincipal EveOAuth2User principal,
                                     @PathVariable UUID pricingProfileId) {
        pricingProfileService.deletePricingProfile(userId(principal), pricingProfileId);
    }

    private long userId(EveOAuth2User principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in again");
        }
        return principal.getDbId();
    }
}
