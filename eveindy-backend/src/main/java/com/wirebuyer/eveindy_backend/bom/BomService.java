package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.inv.InvType;
import com.wirebuyer.eveindy_backend.bom.inv.InvTypesRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class BomService {

    private static final int MANUFACTURING_ACTIVITY_ID = 1;

    private final InvTypesRepository invTypesRepository;

    public BomService(InvTypesRepository invTypesRepository) {
        this.invTypesRepository = invTypesRepository;
    }

    public List<MaterialTotal> calculateMaterials(List<String> choices) {
        List<InvType> blueprints = invTypesRepository.findByTypeNameIn(choices);
        for (InvType blueprint : blueprints) {
            System.out.println(blueprint);
        }

        List<MaterialTotal> totals = new ArrayList<>();
        return totals;
    }
}
