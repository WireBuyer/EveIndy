package com.wirebuyer.eveindy_backend.structures;

import com.wirebuyer.eveindy_backend.security.EveOAuth2User;
import com.wirebuyer.eveindy_backend.structures.dto.SaveStructureRequest;
import com.wirebuyer.eveindy_backend.structures.dto.StructureListDto;
import com.wirebuyer.eveindy_backend.structures.dto.StructureDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/structures")
public class StructureController {
    private final StructureService structureService;

    public StructureController(StructureService structureService) {
        this.structureService = structureService;
    }

    @GetMapping("")
    public List<StructureListDto> getStructures(@AuthenticationPrincipal EveOAuth2User principal) {
        return structureService.getStructures(userId(principal));
    }

    @PostMapping("")
    @ResponseStatus(HttpStatus.CREATED)
    public StructureDto createStructure(@AuthenticationPrincipal EveOAuth2User principal,
                                        @Valid @RequestBody SaveStructureRequest input) {
        return structureService.createStructure(userId(principal), input);
    }

    @GetMapping("/{structureId}")
    public StructureDto getStructure(@AuthenticationPrincipal EveOAuth2User principal,
                                     @PathVariable UUID structureId) {
        return structureService.getStructure(userId(principal), structureId);
    }

    @PutMapping("/{structureId}")
    public StructureDto updateStructure(@AuthenticationPrincipal EveOAuth2User principal,
                                        @PathVariable UUID structureId,
                                        @Valid @RequestBody SaveStructureRequest input) {
        return structureService.updateStructure(userId(principal), structureId, input);
    }

    @DeleteMapping("/{structureId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStructure(@AuthenticationPrincipal EveOAuth2User principal,
                                @PathVariable UUID structureId) {
        structureService.deleteStructure(userId(principal), structureId);
    }

    @PutMapping("/{structureId}/rigs")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateRigs(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID structureId,
                           @NotNull @RequestBody Set<@NotBlank String> rigNames) {
        structureService.updateRigs(userId(principal), structureId, rigNames);
    }

    private long userId(EveOAuth2User principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in again");
        }
        return principal.getDbId();
    }
}
