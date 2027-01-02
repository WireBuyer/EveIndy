package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.calculator.BomCalculator;
import com.wirebuyer.eveindy_backend.bom.domain.BomNode;
import com.wirebuyer.eveindy_backend.bom.domain.BomResult;
import com.wirebuyer.eveindy_backend.bom.domain.MaterialTotal;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.plan.StructureAssignments;
import com.wirebuyer.eveindy_backend.plan.StructureOverride;
import com.wirebuyer.eveindy_backend.plan.repo.PlanRepository;
import com.wirebuyer.eveindy_backend.plan.entity.BuyPrintEntity;
import com.wirebuyer.eveindy_backend.plan.entity.ChildOverrideEntity;
import com.wirebuyer.eveindy_backend.plan.entity.PlanEntity;
import com.wirebuyer.eveindy_backend.plan.entity.RootPrintEntity;
import com.wirebuyer.eveindy_backend.market.MarketPrices;
import com.wirebuyer.eveindy_backend.pricing.PricingSettings;
import com.wirebuyer.eveindy_backend.structures.DefaultStructures;
import com.wirebuyer.eveindy_backend.structures.StructureService;
import com.wirebuyer.eveindy_backend.structures.domain.StructureConfig;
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
    private final MarketPrices marketPrices;

    public BomService(IndustryCatalog industryCatalog, PlanRepository planRepository,
                      BomCalculator bomCalculator, BomTraversal bomTraversal,
                      StructureService structureService, MarketPrices marketPrices) {
        this.marketPrices = marketPrices;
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
        Set<Integer> buyBlueprints = planEntity.getBuyPrints().stream()
                .map(BuyPrintEntity::getBlueprintID)
                .collect(Collectors.toSet());
        // use the buyProductTypeIDs to prevent recursion of those marked ids
        Set<Integer> buyProductTypeIDs = buyBlueprints.stream()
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

        // get the depth of each print, skipping everything below prints marked as buy
        Map<Integer, Integer> depths = bomTraversal.getDepths(rootPrints, buyBlueprints);

        BomResult result = bomCalculator.calculate(rootPrints, depths, buyProductTypeIDs, childOverrides,
                structures);
        return new BomResult(result.builds(), result.shoppingList(), result.totalFee(),
                getPrices(PricingSettings.from(planEntity.getPricingProfile()), result));
    }

    // Items bought use the purchase source, root products use the sale source.
    // HashMap since a price is null when the hub has no orders for that item.
    private Map<Integer, Double> getPrices(PricingSettings settings, BomResult result) {
        Map<Integer, Double> prices = new HashMap<>();
        for (MaterialTotal material : result.shoppingList()) {
            int typeID = material.materialTypeID();
            prices.put(typeID, marketPrices.getPrice(typeID, settings.hub(), settings.purchaseSource()));
        }
        for (BomNode root : result.builds().getOrDefault(0, List.of())) {
            int typeID = root.metadata().productID();
            prices.put(typeID, marketPrices.getPrice(typeID, settings.hub(), settings.saleSource()));
        }
        return prices;
    }

    private StructureAssignments getStructureAssignments(long userId, PlanEntity plan) {
        // collect the structure id of every override. roots go last so they win over children
        Map<Integer, UUID> overrideIds = new LinkedHashMap<>();
        for (ChildOverrideEntity child : plan.getChildOverrides()) {
            if (child.getStructure() != null) {
                overrideIds.put(child.getBlueprintID(), child.getStructure().getId());
            }
        }
        for (RootPrintEntity root : plan.getRootPrints()) {
            if (root.getStructure() != null) {
                overrideIds.put(root.getBlueprintID(), root.getStructure().getId());
            }
        }
        // the plan's default structures, null when not set
        UUID manufacturingId = plan.getDefaultManufacturingStructure() == null ? null
                : plan.getDefaultManufacturingStructure().getId();
        UUID reactionId = plan.getDefaultReactionStructure() == null ? null
                : plan.getDefaultReactionStructure().getId();

        // every distinct structure the plan uses, so they all load in one query
        Set<UUID> structureIds = new HashSet<>(overrideIds.values());
        if (manufacturingId != null) {
            structureIds.add(manufacturingId);
        }
        if (reactionId != null) {
            structureIds.add(reactionId);
        }

        // build the assignments from the structures loaded with their rigs
        Map<UUID, StructureConfig> structures = new HashMap<>();
        structureService.getOwnedStructuresWithRigs(userId, structureIds)
                .forEach((id, structure) -> structures.put(id, StructureConfig.from(structure)));
        Map<Integer, StructureOverride> overrides = new LinkedHashMap<>();
        overrideIds.forEach((blueprintID, structureId) ->
                overrides.put(blueprintID, new StructureOverride(structureId, structures.get(structureId))));
        return new StructureAssignments(
                manufacturingId == null ? DefaultStructures.get(Activity.MANUFACTURING) : structures.get(manufacturingId),
                reactionId == null ? DefaultStructures.get(Activity.REACTION) : structures.get(reactionId),
                overrides);
    }
}
