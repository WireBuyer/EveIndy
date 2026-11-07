package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.bom.BomTraversal;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.dto.UpdatePrintOverridesRequest;
import com.wirebuyer.eveindy_backend.plan.entity.ChildOverrideEntity;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import com.wirebuyer.eveindy_backend.plan.repo.ChildOverrideRepository;
import com.wirebuyer.eveindy_backend.plan.repo.PlanRepository;
import com.wirebuyer.eveindy_backend.structures.StructureService;
import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class PrintSettingsService {
    private final PlanRepository planRepository;
    private final ChildOverrideRepository childOverrideRepository;
    private final BomTraversal bomTraversal;
    private final IndustryCatalog industryCatalog;
    private final StructureService structureService;

    public PrintSettingsService(PlanRepository planRepository, ChildOverrideRepository childOverrideRepository,
                                BomTraversal bomTraversal, IndustryCatalog industryCatalog,
                                StructureService structureService) {
        this.planRepository = planRepository;
        this.childOverrideRepository = childOverrideRepository;
        this.bomTraversal = bomTraversal;
        this.industryCatalog = industryCatalog;
        this.structureService = structureService;
    }

    @Transactional
    public void updatePrintSettings(long userId, UUID planId, UpdatePrintOverridesRequest input) {
        PlanEntity plan = planRepository.findLockedByIdAndUser_Id(planId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
        Map<Integer, RootPrintEntity> roots = new HashMap<>();
        for (RootPrintEntity root : plan.getRootPrints()) {
            roots.put(root.getBlueprintID(), root);
        }

        Map<Integer, PrintMetadata> children = new HashMap<>();
        if (!input.children().isEmpty()) {
            for (int productID : bomTraversal.validateAndGetDepths(plan.getRootPrints()).keySet()) {
                PrintMetadata metadata = industryCatalog.getPrintMetadataForProduct(productID);
                if (metadata != null && !roots.containsKey(metadata.blueprintID())) {
                    children.put(metadata.blueprintID(), metadata);
                }
            }
        }

        // ensure submitted ids are part of the set of active ids
        Set<UUID> structureIds = new HashSet<>();
        for (var update : input.roots()) {
            if (!roots.containsKey(update.blueprintID())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Blueprint is not a root of this plan: " + update.blueprintID());
            }
            validateTimeEfficiency(update.te());
            if (update.structureId() != null) {
                structureIds.add(update.structureId());
            }
        }
        for (var update : input.children()) {
            PrintMetadata metadata = children.get(update.blueprintID());
            if (metadata == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Blueprint is not a selectable child of this plan: " + update.blueprintID());
            }
            validateTimeEfficiency(update.te());
            if (update.structureId() != null) {
                structureIds.add(update.structureId());
            }
        }

        Map<UUID, StructureEntity> structures = structureService.findOwnedStructures(userId, structureIds);

        for (var update : input.roots()) {
            RootPrintEntity root = roots.get(update.blueprintID());
            root.setMe(update.me());
            root.setTe(update.te());
            root.setPrints(update.prints());
            root.setRuns(update.runs());
            root.setStructure(update.structureId() == null ? null : structures.get(update.structureId()));
        }

        if (input.children().isEmpty()) {
            return;
        }
        List<Integer> blueprintIds = new ArrayList<>();
        for (var update : input.children()) {
            blueprintIds.add(update.blueprintID());
        }

        Map<Integer, ChildOverrideEntity> savedChildOverrides = new HashMap<>();
        for (ChildOverrideEntity child :
                childOverrideRepository.findAllByPlan_IdAndBlueprintIDIn(planId, blueprintIds)) {
            savedChildOverrides.put(child.getBlueprintID(), child);
        }
        List<ChildOverrideEntity> changed = new ArrayList<>();
        for (var update : input.children()) {
            ChildOverrideEntity child = savedChildOverrides.computeIfAbsent(update.blueprintID(),
                    blueprintID -> new ChildOverrideEntity(plan, blueprintID));
            child.setMe(update.me());
            child.setTe(update.te());
            child.setPrints(update.prints());
            child.setStructure(update.structureId() == null ? null : structures.get(update.structureId()));
            changed.add(child);
        }
        childOverrideRepository.saveAll(changed);
    }

    private static void validateTimeEfficiency(int te) {
        if (te % 2 != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Time efficiency must be even");
        }
    }
}
