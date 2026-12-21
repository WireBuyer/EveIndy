package com.wirebuyer.eveindy_backend.plan.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddRootPrintRequest(@NotNull @Positive Integer blueprintID) {}
