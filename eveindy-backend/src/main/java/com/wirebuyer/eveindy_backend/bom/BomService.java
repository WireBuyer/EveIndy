package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.entity.InvType;
import com.wirebuyer.eveindy_backend.bom.model.IndustryActivityMaterial;
import com.wirebuyer.eveindy_backend.bom.repo.IndustryActivityMaterialsRepository;
import com.wirebuyer.eveindy_backend.bom.repo.InvTypesRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BomService {

    private static final int MANUFACTURING_ACTIVITY_ID = 1;

    private final InvTypesRepository invTypesRepository;
    private final IndustryActivityMaterialsRepository materialsRepository;

    public BomService(InvTypesRepository invTypesRepository,
                      IndustryActivityMaterialsRepository materialsRepository) {
        this.invTypesRepository = invTypesRepository;
        this.materialsRepository = materialsRepository;
    }

    public List<MaterialTotal> calculateMaterials(List<String> choices) {
        List<InvType> blueprints = invTypesRepository.findByTypeNameIn(choices);
        Map<Integer, Long> quantities = new HashMap<>();

        for (InvType blueprint : blueprints) {
            List<IndustryActivityMaterial> materials = materialsRepository.findMaterials(
                    blueprint.getTypeID(), MANUFACTURING_ACTIVITY_ID);
            System.out.println(materials);

            for (IndustryActivityMaterial material : materials) {
                quantities.merge(material.materialTypeID(), (long) material.quantity(), Long::sum);
            }
        }
        List<MaterialTotal> totals = new ArrayList<>();
        return totals;

//        System.out.println(quantities);

//        for (InvType material : invTypesRepository.findAllById(quantities.keySet())) {
//            totals.add(new MaterialTotal(
//                    material.getTypeID(), material.getTypeName(), quantities.get(material.getTypeID())));
//        }
    }
}
