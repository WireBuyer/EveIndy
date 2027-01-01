package com.wirebuyer.eveindy_backend.research;

import com.wirebuyer.eveindy_backend.research.dto.ResearchRequest;
import com.wirebuyer.eveindy_backend.research.dto.ResearchResultDto;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/research")
public class ResearchController {
    private final ResearchService researchService;

    public ResearchController(ResearchService researchService) {
        this.researchService = researchService;
    }

    @PostMapping("")
    public ResearchResultDto calculateResearch(@Valid @RequestBody ResearchRequest researchRequest) {
        return researchService.calculateResearch(researchRequest);        
    }

}
