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
    @JsonAnySetter
    public void rejectUnknownProperty(String property, Object value) {
        throw new IllegalArgumentException("Unknown structure property: " + property);
    }
}
