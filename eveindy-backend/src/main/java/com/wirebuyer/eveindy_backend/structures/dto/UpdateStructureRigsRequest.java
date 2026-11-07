package com.wirebuyer.eveindy_backend.structures.dto;

import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record UpdateStructureRigsRequest(
        @NotNull Set<@NotNull Integer> rigTypeIDs
) {}
