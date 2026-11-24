package com.wirebuyer.eveindy_backend.structures.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.constraints.*;

import java.util.Set;

public record SaveStructureRequest(
        @NotBlank @Size(max = 75) String name,
        @NotBlank String structureName,
        String systemName,
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double taxRate,
        @NotNull Set<@NotBlank String> rigNames
) {
    // strip once here so validation and every caller see the cleaned name
    public SaveStructureRequest {
        name = name == null ? null : name.strip();
    }

    // reject unknown JSON fields (400) instead of silently ignoring them, so typos don't become nulls
    @JsonAnySetter
    public void rejectUnknownProperty(String property, Object value) {
        throw new IllegalArgumentException("Unknown structure property: " + property);
    }
}
