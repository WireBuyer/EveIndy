package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.dto.BomResponse;
import com.wirebuyer.eveindy_backend.bom.model.ProductionPrint;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class BomController {
    private final BomService bomService;

    public BomController(BomService bomService) {
        this.bomService = bomService;
    }

    // TODO: add a list of new prints to the current plan
    @PostMapping("/add-print")
    public void addPrint(String planId, @RequestBody ProductionPrint productionPrint) {
//        bomService.addPrint(productionPrint);
    }

    // calculate the BOM for the current plan
    // TOOD: rename this endpoint
    @GetMapping("/calculate")
    public BomResponse calculateBom(String planId) {
        // later the user will pass in their plan id (non-null), for now we will use a default
        return BomResponse.from(bomService.calculateBom());
    }
}
