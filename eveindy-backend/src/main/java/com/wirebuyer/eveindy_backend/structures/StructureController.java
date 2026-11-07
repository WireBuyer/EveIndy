package com.wirebuyer.eveindy_backend.structures;

import com.wirebuyer.eveindy_backend.security.EveOAuth2User;
import com.wirebuyer.eveindy_backend.structures.dto.StructureListDto;
import com.wirebuyer.eveindy_backend.structures.dto.StructureDto;
import com.wirebuyer.eveindy_backend.structures.dto.UpdateStructureRigsRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/structures")
public class StructureController {
    private final StructureService structureService;

    public StructureController(StructureService structureService) {
        this.structureService = structureService;
    }

    @GetMapping("/")
    public List<StructureListDto> getStructures(@AuthenticationPrincipal EveOAuth2User principal) {
        return structureService.getStructures(userId(principal));
    }

    @GetMapping("/{structureId}")
    public StructureDto getStructure(@AuthenticationPrincipal EveOAuth2User principal,
                                     @PathVariable UUID structureId) {
        return structureService.getStructure(userId(principal), structureId);
    }

    @PutMapping("/{structureId}/rigs")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateRigs(@AuthenticationPrincipal EveOAuth2User principal, @PathVariable UUID structureId,
                           @Valid @RequestBody UpdateStructureRigsRequest input) {
        structureService.updateRigs(userId(principal), structureId, input.rigTypeIDs());
    }

    private long userId(EveOAuth2User principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in again");
        }
        return principal.getDbId();
    }
}
