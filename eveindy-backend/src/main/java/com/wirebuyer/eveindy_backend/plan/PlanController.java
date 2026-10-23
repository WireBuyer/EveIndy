package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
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

    @GetMapping("")
    public List<PlanEntity> list(@AuthenticationPrincipal EveOAuth2User principal) {
        return planService.list(userId(principal));
    }

    @PostMapping("")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanEntity create(@AuthenticationPrincipal EveOAuth2User principal,
                                           @Valid @RequestBody PlanEntity input) {
        return planService.create(userId(principal), input.getName(), input.getDescription());
    }

    @PutMapping("/{id}")
    public PlanEntity update(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID id,
                             @Valid @RequestBody PlanEntity input) {
        return planService.update(userId(principal), id, input.getName(), input.getDescription());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID id) {
        planService.delete(userId(principal), id);
    }

    private long userId(EveOAuth2User principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in again");
        }
        return principal.getDbId();
    }
}
