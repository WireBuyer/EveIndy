package com.wirebuyer.eveindy_backend.bom;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class BomController {
    private final BomService bomService;

    public BomController(BomService bomService) {
        this.bomService = bomService;
    }


    // eve online bill of materials entry point. pass in blueprint names here
    @GetMapping("/")
    public void bom() {
        // initialize some eve blueprints here
        List<String> choices = List.of("Vexor Blueprint", "Heron Blueprint", "Punisher Blueprint");
        for (MaterialTotal material : bomService.calculateMaterials(choices)) {
            System.out.println(material.materialName() + ": " + material.quantity());
        }
    }
}
