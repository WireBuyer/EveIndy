package com.wirebuyer.eveindy_backend.plan.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.UUID;

public record UpdatePrintOverridesRequest(
        @NotNull List<@NotNull @Valid RootUpdate> roots,
        @NotNull List<@NotNull @Valid ChildUpdate> children
) {
    public record RootUpdate(
            @NotNull Integer blueprintID,
            @NotNull @Min(0) @Max(10) Integer me,
            @NotNull @Min(0) @Max(20) Integer te,
            @NotNull @Positive Integer prints,
            @NotNull @Positive Integer runs,
            UUID structureId
    ) {}

    @JsonIgnoreProperties("runs")
    public record ChildUpdate(
            @NotNull Integer blueprintID,
            @NotNull @Min(0) @Max(10) Integer me,
            @NotNull @Min(0) @Max(20) Integer te,
            @NotNull @Positive Integer prints,
            UUID structureId
    ) {}
}
