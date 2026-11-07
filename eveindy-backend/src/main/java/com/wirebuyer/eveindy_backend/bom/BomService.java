package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.calculator.BomCalculator;
import com.wirebuyer.eveindy_backend.bom.domain.BomResult;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.StructureAssignments;
import com.wirebuyer.eveindy_backend.plan.repo.PlanRepository;
import com.wirebuyer.eveindy_backend.plan.entity.BuyPrintEntity;
import com.wirebuyer.eveindy_backend.plan.entity.ChildOverrideEntity;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import com.wirebuyer.eveindy_backend.structures.StructureService;
import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class BomService {

    private final IndustryCatalog industryCatalog;
    private final PlanRepository planRepository;
    private final BomCalculator bomCalculator;
    private final BomTraversal bomTraversal;
    private final StructureService structureService;

    public BomService(IndustryCatalog industryCatalog, PlanRepository planRepository,
                      BomCalculator bomCalculator, BomTraversal bomTraversal,
                      StructureService structureService) {
        this.planRepository = planRepository;
        this.industryCatalog = industryCatalog;
        this.bomCalculator = bomCalculator;
        this.bomTraversal = bomTraversal;
        this.structureService = structureService;
    }

    // TODO: adjust this to not use the transaction for the entire calculation
    //  copy the data into a domain object or something, need to do more research on this
    @Transactional(readOnly = true)
    public BomResult calculateBom(long dbId, UUID planId) {
        // gets all the settings that need to be factored in

        // load the plan only if it belongs to the current user
        PlanEntity planEntity = planRepository.findByIdAndUser_Id(planId, dbId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
        List<RootPrintEntity> rootPrints = planEntity.getRootPrints();
        // use the buyProductTypeIDs to prevent recursion of those marked ids
        Set<Integer> buyProductTypeIDs = planEntity.getBuyPrints().stream()
                .map(BuyPrintEntity::getBlueprintID)
                .map(industryCatalog::getPrintMetadata)
                .filter(Objects::nonNull)
                .map(PrintMetadata::productID)
                .collect(Collectors.toSet());
        // get the child print overrides
        Map<Integer, ChildOverrideEntity> childOverrides = new LinkedHashMap<>();
        for (ChildOverrideEntity child : planEntity.getChildOverrides()) {
            childOverrides.put(child.getBlueprintID(), child);
        }

        // stores the defaults and a map of the overrides
        StructureAssignments structures = getStructureAssignments(dbId, planEntity);

        // get the depth of each print
        Map<Integer, Integer> depths = bomTraversal.validateAndGetDepths(rootPrints);

        return bomCalculator.calculate(rootPrints, depths, buyProductTypeIDs, childOverrides,
                structures);
    }

    private StructureAssignments getStructureAssignments(long userId, PlanEntity plan) {
        Map<Integer, StructureEntity> overrides = new LinkedHashMap<>();
        Set<UUID> structureIds = new HashSet<>();
        for (ChildOverrideEntity child : plan.getChildOverrides()) {
            StructureEntity structure = child.getStructure();
            if (structure != null) {
                structureIds.add(structure.getId());
                overrides.put(child.getBlueprintID(), structure);
            }
        }
        for (RootPrintEntity root : plan.getRootPrints()) {
            StructureEntity structure = root.getStructure();
            if (structure != null) {
                structureIds.add(structure.getId());
                overrides.put(root.getBlueprintID(), structure);
            }
        }
        StructureEntity manufacturing = plan.getDefaultManufacturingStructure();
        StructureEntity reaction = plan.getDefaultReactionStructure();
        if (manufacturing != null) {
            structureIds.add(manufacturing.getId());
        }
        if (reaction != null) {
            structureIds.add(reaction.getId());
        }
        // The fetch initializes rigs on the entities already managed by this transaction.
        structureService.getStructuresWithRigs(userId, structureIds);
        return new StructureAssignments(manufacturing, reaction, overrides);
    }
}
