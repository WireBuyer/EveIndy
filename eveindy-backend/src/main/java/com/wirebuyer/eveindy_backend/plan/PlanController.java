package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.plan.dto.BuyOptionDto;
import com.wirebuyer.eveindy_backend.plan.dto.PlanListDto;
import com.wirebuyer.eveindy_backend.plan.dto.PlanDto;
import com.wirebuyer.eveindy_backend.plan.dto.RootPrintDto;
import com.wirebuyer.eveindy_backend.plan.dto.UpdateBuyPrintsRequest;
import com.wirebuyer.eveindy_backend.plan.dto.UpdatePrintOverridesRequest;
import com.wirebuyer.eveindy_backend.plan.dto.UpdatePlanDefaultsRequest;
import com.wirebuyer.eveindy_backend.security.EveOAuth2User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/plans")
public class PlanController {

    private final PlanService planService;
    private final RootPrintService rootPrintService;
    private final BuyPrintService buyPrintService;
    private final PrintSettingsService printSettingsService;

    public PlanController(PlanService planService, RootPrintService rootPrintService,
                          BuyPrintService buyPrintService, PrintSettingsService printSettingsService) {
        this.planService = planService;
        this.rootPrintService = rootPrintService;
        this.buyPrintService = buyPrintService;
        this.printSettingsService = printSettingsService;
    }

    // List the authenticated user's plans.
    @GetMapping("")
    public List<PlanListDto> getPlans(@AuthenticationPrincipal EveOAuth2User principal) {
        return planService.getPlans(userId(principal));
    }

    // Create a plan for the authenticated user.
    @PostMapping("")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanListDto createPlan(@AuthenticationPrincipal EveOAuth2User principal,
                                 @RequestParam @NotBlank @Size(max = 75) String name,
                                 @RequestParam(required = false) @Size(max = 100) String description) {
        return PlanListDto.from(planService.createPlan(userId(principal), name, description));
    }

    // Get an owned plan's data.
    @GetMapping("/{planId}")
    public PlanDto getPlan(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID planId) {
        return planService.getPlan(userId(principal), planId);
    }

    // Update only the supplied metadata fields of an owned plan.
    // TODO: consider moving request params into a request body
    @PatchMapping("/{planId}")
    public PlanListDto updatePlan(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID planId,
                                 @RequestParam(required = false) @Size(max = 75) String name,
                                 @RequestParam(required = false) @Size(max = 100) String description) {
        if (name == null && description == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "At least one of name or description must be provided");
        }
        if (name != null && name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name must not be blank");
        }
        return PlanListDto.from(planService.updatePlan(userId(principal), planId, name, description));
    }

    // Replace an owned plan's defaults: default structures and pricing profile.
    @PutMapping("/{planId}/defaults")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateDefaults(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID planId,
                               @Valid @RequestBody UpdatePlanDefaultsRequest defaultsRequest) {
        planService.updateDefaults(userId(principal), planId, defaultsRequest);
    }

    // Delete an owned plan.
    @DeleteMapping("/{planId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlan(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID planId) {
        planService.deletePlan(userId(principal), planId);
    }

    // List buildable descendants and their saved buy selections.
    @GetMapping("/{planId}/buy-options")
    public Map<Integer, List<BuyOptionDto>> getBuyOptions(@AuthenticationPrincipal EveOAuth2User principal,
                                                          @PathVariable UUID planId,
                                                          @RequestParam(defaultValue = "false") boolean pruned) {
        return buyPrintService.getBuyOptions(userId(principal), planId, pruned);
    }

    @PatchMapping("/{planId}/buy-prints")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateBuyPrints(@AuthenticationPrincipal EveOAuth2User principal,
                                   @PathVariable UUID planId,
                                   @Valid @RequestBody UpdateBuyPrintsRequest input) {
        buyPrintService.updateBuyPrints(userId(principal), planId, input);
    }

    @PatchMapping("/{planId}/print-settings")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updatePrintSettings(@AuthenticationPrincipal EveOAuth2User principal,
                                    @PathVariable UUID planId,
                                    @Valid @RequestBody UpdatePrintOverridesRequest input) {
        printSettingsService.updatePrintSettings(userId(principal), planId, input);
    }

    // Add a root print by name to an owned plan.
    @PostMapping("/{planId}/root-prints")
    @ResponseStatus(HttpStatus.CREATED)
    public RootPrintDto addRootPrint(@AuthenticationPrincipal EveOAuth2User principal,
                                        @PathVariable UUID planId, @RequestBody String blueprintName) {
        return rootPrintService.addRootPrint(userId(principal), planId, blueprintName);
    }

    // Remove a root print from an owned plan.
    @DeleteMapping("/{planId}/root-prints/{rootId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRootPrint(@AuthenticationPrincipal EveOAuth2User principal,
                                @PathVariable UUID planId, @PathVariable int rootId) {
        rootPrintService.deleteRootPrint(userId(principal), planId, rootId);
    }

    private long userId(EveOAuth2User principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in again");
        }
        return principal.getDbId();
    }
}
