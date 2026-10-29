package com.wirebuyer.eveindy_backend.bom;

import com.wirebuyer.eveindy_backend.bom.dto.BomResultDto;
import com.wirebuyer.eveindy_backend.security.EveOAuth2User;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class BomController {
    private final BomService bomService;

    public BomController(BomService bomService) {
        this.bomService = bomService;
    }

    // calculate the BOM for the current plan
    @GetMapping("/calculate")
    public BomResultDto calculateBom(
            @AuthenticationPrincipal EveOAuth2User principal,
            @RequestParam UUID planId
    ) {
        return BomResultDto.from(bomService.calculateBom(principal.getDbId(), planId));
    }
}
