package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.calculator.BomCalculator;
import com.wirebuyer.eveindy_backend.bom.domain.BomResult;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.repo.PlanRepository;
import com.wirebuyer.eveindy_backend.plan.entity.BuyPrintEntity;
import com.wirebuyer.eveindy_backend.plan.entity.ChildOverrideEntity;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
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

    public BomService(IndustryCatalog industryCatalog, PlanRepository planRepository,
                      BomCalculator bomCalculator, BomTraversal bomTraversal) {
        this.planRepository = planRepository;
        this.industryCatalog = industryCatalog;
        this.bomCalculator = bomCalculator;
        this.bomTraversal = bomTraversal;
    }

    @Transactional(readOnly = true)
    public BomResult calculateBom(long dbId, UUID planId) {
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

        // get the depth of each print
        Map<Integer, Integer> depths = bomTraversal.validateAndGetDepths(rootPrints);

        return bomCalculator.calculate(rootPrints, depths, buyProductTypeIDs, childOverrides);
    }
}
