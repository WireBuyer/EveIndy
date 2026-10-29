package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.plan.dto.PlanListDto;
import com.wirebuyer.eveindy_backend.plan.dto.PlanResponse;
import com.wirebuyer.eveindy_backend.plan.dto.RootPrintDto;
import com.wirebuyer.eveindy_backend.plan.dto.UpdateRootPrintRequest;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import com.wirebuyer.eveindy_backend.security.EveOAuth2User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/plan")
public class PlanController {

    private final PlanService planService;

    public PlanController(PlanService planService) {
        this.planService = planService;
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
    public PlanResponse getPlan(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID planId) {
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

    // Add a root print by name to an owned plan.
    @PostMapping("/{planId}/root-prints")
    @ResponseStatus(HttpStatus.CREATED)
    public RootPrintDto addRootPrint(@AuthenticationPrincipal EveOAuth2User principal,
                                        @PathVariable UUID planId, @RequestBody String blueprintName) {
        return planService.addRootPrint(userId(principal), planId, blueprintName);
    }

    // Update a root print's ME, TE, runs, and print count.
    @PutMapping("/{planId}/root-prints/{rootId}")
    public RootPrintEntity updateRootPrint(@AuthenticationPrincipal EveOAuth2User principal,
                                           @PathVariable UUID planId, @PathVariable int rootId,
                                           @RequestBody UpdateRootPrintRequest input) {
        return planService.updateRootPrint(userId(principal), planId, rootId, input);
    }

    // Remove a root print from an owned plan.
    @DeleteMapping("/{planId}/root-prints/{rootId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRootPrint(@AuthenticationPrincipal EveOAuth2User principal,
                                @PathVariable UUID planId, @PathVariable int rootId) {
        planService.deleteRootPrint(userId(principal), planId, rootId);
    }

    private long userId(EveOAuth2User principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in again");
        }
        return principal.getDbId();
    }
}
