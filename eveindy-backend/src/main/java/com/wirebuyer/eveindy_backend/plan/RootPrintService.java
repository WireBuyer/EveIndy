package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.bom.BomTraversal;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.dto.RootPrintDto;
import com.wirebuyer.eveindy_backend.plan.dto.UpdateRootPrintRequest;
import com.wirebuyer.eveindy_backend.plan.entity.BuyPrintEntity;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class RootPrintService {

    private final PlanRepository planRepository;
    private final RootPrintRepository rootPrintRepository;
    private final BuyPrintRepository buyPrintRepository;
    private final BomTraversal bomTraversal;
    private final IndustryCatalog industryCatalog;

    public RootPrintService(PlanRepository planRepository, RootPrintRepository rootPrintRepository,
                            BuyPrintRepository buyPrintRepository, BomTraversal bomTraversal,
                            IndustryCatalog industryCatalog) {
        this.planRepository = planRepository;
        this.rootPrintRepository = rootPrintRepository;
        this.buyPrintRepository = buyPrintRepository;
        this.bomTraversal = bomTraversal;
        this.industryCatalog = industryCatalog;
    }

    @Transactional
    public RootPrintDto addRootPrint(long userId, UUID planId, String blueprintName) {
        // Lock the plan until commit so concurrent additions validate against the latest roots.
        PlanEntity plan = findLockedOwnedPlan(userId, planId);

        int blueprintID;
        try {
            blueprintID = industryCatalog.typeIDFromName(blueprintName.strip());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }

        // check for duplicates
        if (plan.getRootPrints().stream()
                .anyMatch(root -> root.getBlueprintID() == blueprintID)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Blueprint already exists in this plan");
        }

        RootPrintEntity root = new RootPrintEntity();
        root.setPlan(plan);
        root.setBlueprintID(blueprintID);
        root.setMe(0);
        root.setTe(0);
        root.setRuns(1);
        root.setPrints(1);

        // Validate the existing roots together with the new root before saving it.
        List<RootPrintEntity> roots = new ArrayList<>(plan.getRootPrints());
        roots.add(root);
        try {
            bomTraversal.validateAndGetDepths(roots);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }

        // save if all checks passed
        plan.getRootPrints().add(root);
        String name = industryCatalog.getPrintMetadata(root.getBlueprintID()).blueprintName();
        return new RootPrintDto(root.getBlueprintID(), name,
                root.getMe(), root.getTe(), root.getRuns(), root.getPrints());
    }

    @Transactional
    public RootPrintEntity updateRootPrint(long userId, UUID planId, int rootId, UpdateRootPrintRequest input) {
        findLockedOwnedPlan(userId, planId);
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
        PlanEntity plan = findLockedOwnedPlan(userId, planId);
        boolean removed = plan.getRootPrints().removeIf(root -> root.getBlueprintID() == rootId);
        if (!removed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Root print not found");
        }

        // cleanup lingering ids by seeing what the plan uses and what we have saved
        // this function returns product ids not print ids. convert it. the nonnull part is to remove raw materials
        Set<Integer> usedPrints = bomTraversal.validateAndGetDepths(plan.getRootPrints()).keySet()
                .stream()
                .map(industryCatalog::getPrintMetadataForProduct)
                .filter(Objects::nonNull)
                .map(PrintMetadata::blueprintID)
                .collect(Collectors.toSet());

        // have to get all saved prints
        Set<Integer> savedPrints = plan.getBuyPrints().stream()
                .map(BuyPrintEntity::getBlueprintID)
                .collect(Collectors.toSet());

        savedPrints.removeAll(usedPrints);
        // batch delete the remaining prints from the db
        if (!savedPrints.isEmpty()) {
            buyPrintRepository.deleteBlueprints(planId, savedPrints);
        }
    }

    private PlanEntity findLockedOwnedPlan(long userId, UUID planId) {
        return planRepository.findLockedByIdAndUser_Id(planId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
    }
}
