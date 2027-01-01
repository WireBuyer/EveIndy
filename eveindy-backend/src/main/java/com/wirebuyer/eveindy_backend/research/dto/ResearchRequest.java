package com.wirebuyer.eveindy_backend.research.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ResearchRequest(
        @NotNull @Positive Integer blueprintID,
        @NotNull @Min(0) @Max(10) Integer meCurrent,
        @NotNull @Min(0) @Max(10) Integer meTarget,
        @NotNull @Min(0) @Max(20) Integer teCurrent,
        @NotNull @Min(0) @Max(20) Integer teTarget
) {
    // these run even when a level is missing, so they skip nulls and leave those to @NotNull
    @AssertTrue(message = "Time efficiency must be even")
    public boolean isTeEven() {
        return teCurrent == null || teTarget == null || (teCurrent % 2 == 0 && teTarget % 2 == 0);
    }

    @AssertTrue(message = "Current level can't be higher than target level")
    public boolean isLevelOrderValid() {
        return meCurrent == null || meTarget == null || teCurrent == null || teTarget == null
                || (meCurrent <= meTarget && teCurrent <= teTarget);
    }
}
