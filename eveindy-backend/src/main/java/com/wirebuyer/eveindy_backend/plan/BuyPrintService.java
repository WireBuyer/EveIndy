package com.wirebuyer.eveindy_backend.plan;

import com.wirebuyer.eveindy_backend.bom.BomTraversal;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.dto.BuyOptionDto;
import com.wirebuyer.eveindy_backend.plan.dto.BuyOptionsDto;
import com.wirebuyer.eveindy_backend.plan.dto.UpdateBuyPrintsRequest;
import com.wirebuyer.eveindy_backend.plan.entity.BuyPrintEntity;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import com.wirebuyer.eveindy_backend.plan.repo.BuyPrintRepository;
import com.wirebuyer.eveindy_backend.plan.repo.PlanRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class BuyPrintService {

    private record BuyCandidate(PrintMetadata metadata, int depth) {}


    private final PlanRepository planRepository;
    private final BuyPrintRepository buyPrintRepository;
    private final BomTraversal bomTraversal;
    private final IndustryCatalog industryCatalog;

    public BuyPrintService(PlanRepository planRepository, BuyPrintRepository buyPrintRepository,
                           BomTraversal bomTraversal, IndustryCatalog industryCatalog) {
        this.planRepository = planRepository;
        this.buyPrintRepository = buyPrintRepository;
        this.bomTraversal = bomTraversal;
        this.industryCatalog = industryCatalog;
    }

    public BuyOptionsDto getBuyOptions(long userId, UUID planId) {
        PlanEntity plan = getOwnedPlan(userId, planId);
        Set<Integer> buyBlueprints = buyPrintRepository.findAllByPlan_Id(planId).stream()
                .map(BuyPrintEntity::getBlueprintID)
                .collect(Collectors.toSet());

        Map<Integer, Integer> fullDepths = bomTraversal.validateAndGetDepths(plan.getRootPrints());
        // pruned hides prints that are only reachable through prints marked as buy
        Map<Integer, Integer> prunedDepths = bomTraversal.getDepths(plan.getRootPrints(), buyBlueprints);
        return new BuyOptionsDto(
                groupByDepth(plan, fullDepths, buyBlueprints),
                groupByDepth(plan, prunedDepths, buyBlueprints));
    }

    private Map<Integer, List<BuyOptionDto>> groupByDepth(PlanEntity plan, Map<Integer, Integer> depths,
                                                          Set<Integer> buyBlueprints) {
        Map<Integer, List<BuyOptionDto>> options = new TreeMap<>();
        toBuyCandidates(plan, depths).values().forEach(candidate -> {
            PrintMetadata metadata = candidate.metadata();
            options.computeIfAbsent(candidate.depth(), depth -> new ArrayList<>())
                    .add(new BuyOptionDto(metadata.blueprintID(), metadata.blueprintName(),
                            metadata.activity(), buyBlueprints.contains(metadata.blueprintID())));
        });
        options.values().forEach(depth ->
                depth.sort(Comparator.comparingInt(BuyOptionDto::blueprintID)));
        return options;
    }

    @Transactional
    public void updateBuyPrints(long userId, UUID planId, UpdateBuyPrintsRequest input) {
        PlanEntity plan = findLockedOwnedPlan(userId, planId);

        // check if an id is repeated in both buy and build
        Set<Integer> buyBlueprints = new HashSet<>(input.buy());
        Set<Integer> buildBlueprints = new HashSet<>(input.build());
        if (!Collections.disjoint(buyBlueprints, buildBlueprints)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A blueprint cannot be marked both buy and build");
        }
        
        // check if all requested updates are valid ids in this plan
        Set<Integer> requestedBlueprints = new HashSet<>(buyBlueprints);
        requestedBlueprints.addAll(buildBlueprints);
        Map<Integer, BuyCandidate> candidates = getBuyCandidates(plan);
        for (int blueprintID : requestedBlueprints) {
            if (!candidates.containsKey(blueprintID)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Blueprint is not a selectable component of this plan: " + blueprintID);
            }
        }

        if (!buildBlueprints.isEmpty()) {
            buyPrintRepository.deleteBlueprints(planId, buildBlueprints);
        }
        if (buyBlueprints.isEmpty()) {
            return;
        }

        // remove ids for already existing buy print choices
        for (BuyPrintEntity existing :
                buyPrintRepository.findAllByPlan_IdAndBlueprintIDIn(planId, buyBlueprints)) {
            buyBlueprints.remove(existing.getBlueprintID());
        }
        
        List<BuyPrintEntity> additions = new ArrayList<>();
        for (int blueprintID : buyBlueprints) {
            additions.add(new BuyPrintEntity(plan, blueprintID));
        }
        buyPrintRepository.saveAll(additions);
    }

    private Map<Integer, BuyCandidate> getBuyCandidates(PlanEntity plan) {
        return toBuyCandidates(plan, bomTraversal.validateAndGetDepths(plan.getRootPrints()));
    }

    private Map<Integer, BuyCandidate> toBuyCandidates(PlanEntity plan, Map<Integer, Integer> depths) {
        Set<Integer> rootBlueprints = plan.getRootPrints().stream()
                .map(RootPrintEntity::getBlueprintID)
                .collect(Collectors.toSet());
        Map<Integer, BuyCandidate> candidates = new HashMap<>();
        depths.forEach((productID, depth) -> {
            PrintMetadata metadata = industryCatalog.getPrintMetadataForProduct(productID);
            if (metadata != null && !rootBlueprints.contains(metadata.blueprintID())) {
                candidates.put(metadata.blueprintID(), new BuyCandidate(metadata, depth));
            }
        });
        return candidates;
    }

    private PlanEntity findLockedOwnedPlan(long userId, UUID planId) {
        return planRepository.findLockedByIdAndUser_Id(planId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
    }

    private PlanEntity getOwnedPlan(long userId, UUID planId) {
        return planRepository.findByIdAndUser_Id(planId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
    }
}
