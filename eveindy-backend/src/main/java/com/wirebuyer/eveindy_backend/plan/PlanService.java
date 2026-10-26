package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.bom.BomInputHelper;
import com.wirebuyer.eveindy_backend.bom.BomService;
import com.wirebuyer.eveindy_backend.bom.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.bom.model.ProductionPrint;
import com.wirebuyer.eveindy_backend.plan.dto.PlanListDto;
import com.wirebuyer.eveindy_backend.plan.dto.PlanResponse;
import com.wirebuyer.eveindy_backend.plan.dto.RootPrintDto;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import com.wirebuyer.eveindy_backend.security.repo.EveUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
// sets the default transaction behavior to read only
@Transactional(readOnly = true)
public class PlanService {

    private final PlanRepository planRepository;
    private final RootPrintRepository rootPrintRepository;
    private final EveUserRepository eveUserRepository;
    private final BomService bomService;
    private final BomInputHelper inputHelper;

    public PlanService(PlanRepository planRepository, RootPrintRepository rootPrintRepository,
                       EveUserRepository eveUserRepository,
                       BomService bomService, BomInputHelper inputHelper) {
        this.planRepository = planRepository;
        this.rootPrintRepository = rootPrintRepository;
        this.eveUserRepository = eveUserRepository;
        this.bomService = bomService;
        this.inputHelper = inputHelper;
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
    public PlanResponse getPlan(long userId, UUID planId) {
        PlanEntity plan = findOwnedPlan(userId, planId);
        List<RootPrintDto> roots = new ArrayList<>();
        for (RootPrintEntity root : plan.getRootPrints()) {
            PrintMetadata metadata = inputHelper.getMetadataForPrint().get(root.getBlueprintID());
            if (metadata == null) {
                throw new IllegalStateException("Missing print metadata for blueprint ID: " + root.getBlueprintID());
            }
            String name = metadata.blueprintName();
            roots.add(new RootPrintDto(root.getBlueprintID(), name,
                    root.getMe(), root.getTe(), root.getRuns(), root.getPrints()));
        }
        return new PlanResponse(roots);
    }

    @Transactional
    public PlanEntity updatePlan(long userId, UUID planId, String name, String description) {
        PlanEntity plan = findOwnedPlan(userId, planId);
        plan.setName(name.strip());
        plan.setDescription(description);
        return planRepository.save(plan);
    }

    @Transactional
    public void deletePlan(long userId, UUID planId) {
        planRepository.delete(findOwnedPlan(userId, planId));
    }

    @Transactional
    public RootPrintDto addRootPrint(long userId, UUID planId, String blueprintName) {
        // Lock the plan until commit so concurrent additions validate against the latest roots.
        PlanEntity plan = planRepository.findLockedByIdAndUser_Id(planId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));

        ProductionPrint input;
        try {
            input = new ProductionPrint(inputHelper.typeIDFromName(blueprintName.strip()), 0, 0, 1, 1);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }

        // check for duplicates
        if (plan.getRootPrints().stream()
                .anyMatch(root -> root.getBlueprintID() == input.blueprintID())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Blueprint already exists in this plan");
        }

        // populate a list of all existing root prints, add the new one, then validate
        List<ProductionPrint> roots = new ArrayList<>();
        for (RootPrintEntity root : plan.getRootPrints()) {
            roots.add(new ProductionPrint(root.getBlueprintID(), root.getMe(), root.getTe(),
                    root.getRuns(), root.getPrints()));
        }
        roots.add(input);
        try {
            bomService.validateAndGetDepths(roots);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }

        // save if all checks passed
        RootPrintEntity root = new RootPrintEntity();
        root.setPlan(plan);
        root.setBlueprintID(input.blueprintID());
        root.setMe(input.me());
        root.setTe(input.te());
        root.setRuns(input.runs());
        root.setPrints(input.prints());
        plan.getRootPrints().add(root);
        String name = inputHelper.getMetadataForPrint().get(root.getBlueprintID()).blueprintName();
        return new RootPrintDto(root.getBlueprintID(), name,
                root.getMe(), root.getTe(), root.getRuns(), root.getPrints());
    }

    @Transactional
    public RootPrintEntity updateRootPrint(long userId, UUID planId, int rootId, ProductionPrint input) {
        findOwnedPlan(userId, planId);
        RootPrintEntity root = rootPrintRepository.findByPlan_IdAndBlueprintID(planId, rootId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Root print not found"));
        if (root.getBlueprintID() != input.blueprintID()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A root print's blueprint cannot be changed");
        }
        root.setMe(input.me());
        root.setTe(input.te());
        root.setRuns(input.runs());
        root.setPrints(input.prints());
        return root;
    }

    @Transactional
    public void deleteRootPrint(long userId, UUID planId, int rootId) {
        findOwnedPlan(userId, planId);
        RootPrintEntity root = rootPrintRepository.findByPlan_IdAndBlueprintID(planId, rootId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Root print not found"));
        rootPrintRepository.delete(root);
    }

    private PlanEntity findOwnedPlan(long userId, UUID planId) {
        return planRepository.findByIdAndUser_Id(planId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
    }

}
