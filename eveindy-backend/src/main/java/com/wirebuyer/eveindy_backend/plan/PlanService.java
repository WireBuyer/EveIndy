package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.dto.PlanListDto;
import com.wirebuyer.eveindy_backend.plan.dto.PlanDto;
import com.wirebuyer.eveindy_backend.plan.dto.RootPrintDto;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import com.wirebuyer.eveindy_backend.plan.repo.PlanRepository;
import com.wirebuyer.eveindy_backend.security.repo.EveUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// TODO: remove the http exceptions being used here and make custom ones

@Service
// sets the default transaction behavior to read only
@Transactional(readOnly = true)
public class PlanService {

    private final PlanRepository planRepository;
    private final EveUserRepository eveUserRepository;
    private final IndustryCatalog industryCatalog;

    public PlanService(PlanRepository planRepository, EveUserRepository eveUserRepository,
                       IndustryCatalog industryCatalog) {
        this.planRepository = planRepository;
        this.eveUserRepository = eveUserRepository;
        this.industryCatalog = industryCatalog;
    }

    // follows the default transaction behavior
    public List<PlanListDto> getPlans(long userId) {
        return planRepository.findAllByUser_IdOrderByNameAsc(userId).stream()
                .map(PlanListDto::from)
                .toList();
    }

    // overrides the default and allows writes
    @Transactional
    public PlanEntity createPlan(long userId, String name, String description) {
        PlanEntity plan = new PlanEntity(eveUserRepository.getReferenceById(userId), name.strip(), description);
        return planRepository.save(plan);
    }

    // get the plan and its metadata. turns the fields into dtos
    public PlanDto getPlan(long userId, UUID planId) {
        PlanEntity plan = findOwnedPlan(userId, planId);
        List<RootPrintDto> roots = new ArrayList<>();
        for (RootPrintEntity root : plan.getRootPrints()) {
            PrintMetadata metadata = industryCatalog.getPrintMetadata(root.getBlueprintID());
            if (metadata == null) {
                throw new IllegalStateException("Missing print metadata for blueprint ID: " + root.getBlueprintID());
            }
            String name = metadata.blueprintName();
            roots.add(new RootPrintDto(root.getBlueprintID(), name,
                    root.getMe(), root.getTe(), root.getRuns(), root.getPrints()));
        }
        return new PlanDto(roots);
    }

    @Transactional
    public PlanEntity updatePlan(long userId, UUID planId, String name, String description) {
        PlanEntity plan = findOwnedPlan(userId, planId);
        plan.setName(name.strip());
        plan.setDescription(description);
        return plan;
    }

    @Transactional
    public void deletePlan(long userId, UUID planId) {
        planRepository.delete(findOwnedPlan(userId, planId));
    }

    private PlanEntity findOwnedPlan(long userId, UUID planId) {
        return planRepository.findByIdAndUser_Id(planId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
    }

}
