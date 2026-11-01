package com.wirebuyer.eveindy_backend.plan.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record UpdateBuyPrintsRequest(
        @NotNull List<@NotNull @Positive Integer> buy,
        @NotNull List<@NotNull @Positive Integer> build
) {}
