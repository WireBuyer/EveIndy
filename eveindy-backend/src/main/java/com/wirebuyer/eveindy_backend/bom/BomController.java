package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.model.ProductionPrint;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class BomController {
    private final BomService bomService;

    public BomController(BomService bomService) {
        this.bomService = bomService;
    }

    // TODO: add a list of new prints to the current plan
    @PostMapping("/add-print")
    public void addPrint(String planId, @RequestBody ProductionPrint productionPrint) {
//        bomService.addPrint(productionPrint);
        return;
    }


    // calculate materials for the roots of the current plan
    @GetMapping("/")
    public void calculateMaterials(String planId) {
        // later the user will pass in their plan id (non-null), for now we will use a default
        // initialize a list of ProductionPrints here to simulate a plan's root prints field
        // 971 is a Vexor Blueprint
        // 688 is a Raven Blueprint
        List<ProductionPrint> productionPrints = List.of(
//                new ProductionPrint(971, 1, 1, 0, 0),
                new ProductionPrint(688, 1, 1, 0, 0)
        );
        bomService.calculateMaterials(productionPrints);
//        for (MaterialTotal material : bomService.calculateMaterials(productionPrints)) {
//            System.out.println(material.materialName() + ": " + material.quantity());
//        }

    }
}
