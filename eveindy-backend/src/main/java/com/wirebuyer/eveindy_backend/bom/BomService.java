package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.entity.InvType;
import com.wirebuyer.eveindy_backend.bom.model.BomGraph;
import com.wirebuyer.eveindy_backend.bom.repo.InvTypesRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BomService {

    private final InvTypesRepository invTypesRepository;
    private final BomGraphBuilder graphBuilder;
    private final BomCalculator calculator;

    public BomService(InvTypesRepository invTypesRepository,
                      BomGraphBuilder graphBuilder,
                      BomCalculator calculator) {
        this.invTypesRepository = invTypesRepository;
        this.graphBuilder = graphBuilder;
        this.calculator = calculator;
    }

    public List<MaterialTotal> calculateMaterials(List<String> choices) {
        List<InvType> blueprints = invTypesRepository.findByTypeNameIn(choices);
        BomGraph graph = graphBuilder.build(blueprints);
        return calculator.calculate(graph);
    }
}
