package com.wirebuyer.eveindy_backend.industry;

import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.industry.dto.BlueprintOptionDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/blueprints")
public class BlueprintController {
    // all blueprints and reaction formulas sorted by name, built once since the catalog never changes
    // no service for this since it's just a map and sort
    private final List<BlueprintOptionDto> blueprints;
    // the same list, but only blueprints that can be researched for ME or TE
    private final List<BlueprintOptionDto> researchableBlueprints;

    public BlueprintController(IndustryCatalog industryCatalog) {
        List<PrintMetadata> sorted = industryCatalog.getAllPrints().stream()
                .sorted(Comparator.comparing(PrintMetadata::blueprintName))
                .toList();
        this.blueprints = sorted.stream()
                .map(BlueprintController::toDto)
                .toList();
        this.researchableBlueprints = sorted.stream()
                .filter(print -> industryCatalog.isResearchable(print.blueprintID()))
                .map(BlueprintController::toDto)
                .toList();
    }

    @GetMapping("")
    public List<BlueprintOptionDto> getBlueprints(@RequestParam(defaultValue = "false") boolean researchableOnly) {
        return researchableOnly ? researchableBlueprints : blueprints;
    }

    // if the file grows move this too to follow the pattern of the rest of the codebase
    private static BlueprintOptionDto toDto(PrintMetadata print) {
        return new BlueprintOptionDto(print.blueprintID(), print.blueprintName());
    }
}
