package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.entity.ProductionPrint;
import com.wirebuyer.eveindy_backend.bom.repo.InvTypesRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BomService {

    private final InvTypesRepository invTypesRepository;
//    private final BomGraphBuilder graphBuilder;
//    private final BomCalculator calculator;

    public BomService(InvTypesRepository invTypesRepository
//                      BomGraphBuilder graphBuilder,
//                      BomCalculator calculator
    ) {
        this.invTypesRepository = invTypesRepository;
//        this.graphBuilder = graphBuilder;
//        this.calculator = calculator;
    }

    public List<MaterialTotal> calculateMaterials(List<ProductionPrint> productionPrints) {
        // got the plan id from the user
        // get the plan info from the database
        // pull the plan data out like the list of root prints (simulated here with the param)

        // TODO: at this point now
        // start making a node out of the list of roots
        // get its materials and recursively make a node of the children later, first just the roots









//        Set<Integer> rootBlueprintIDs = new HashSet<>();
//        Map<Integer, ProductionPrint> printSettings = new HashMap<>();
//        for (InvType blueprint : blueprints) {
//            int blueprintID = blueprint.getTypeID();
//            rootBlueprintIDs.add(blueprintID);
//            printSettings.put(blueprintID, new ProductionPrint(blueprintID, 1L));
//        }
//
//        BomPlan plan = new BomPlan(rootBlueprintIDs, printSettings);
//        BomGraph graph = graphBuilder.build(plan);
//        return calculator.calculate(graph, plan).materialTotals();
        List<MaterialTotal> materialTotals = new ArrayList<>();
        return materialTotals;
    }
}
