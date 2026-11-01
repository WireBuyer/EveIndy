package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.plan.dto.BuyOptionDto;
import com.wirebuyer.eveindy_backend.plan.dto.PlanListDto;
import com.wirebuyer.eveindy_backend.plan.dto.PlanDto;
import com.wirebuyer.eveindy_backend.plan.dto.RootPrintDto;
import com.wirebuyer.eveindy_backend.plan.dto.UpdateBuyPrintsRequest;
import com.wirebuyer.eveindy_backend.plan.dto.UpdatePrintOverridesRequest;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.security.EveOAuth2User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/plan")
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
    public PlanEntity createPlan(@AuthenticationPrincipal EveOAuth2User principal,
                                           @Valid @RequestBody PlanEntity input) {
        return planService.createPlan(userId(principal), input.getName(), input.getDescription());
    }

    // Get an owned plan's data.
    @GetMapping("/{planId}")
    public PlanDto getPlan(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID planId) {
        return planService.getPlan(userId(principal), planId);
    }

    // Update an owned plan's name and description.
    @PutMapping("/{planId}")
    public PlanEntity updatePlan(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID planId,
                             @Valid @RequestBody PlanEntity input) {
        return planService.updatePlan(userId(principal), planId, input.getName(), input.getDescription());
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
                                                          @PathVariable UUID planId) {
        return buyPrintService.getBuyOptions(userId(principal), planId);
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
