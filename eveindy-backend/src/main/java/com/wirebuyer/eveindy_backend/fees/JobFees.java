package com.wirebuyer.eveindy_backend.fees;

import com.fasterxml.jackson.annotation.JsonProperty;

public record JobFees(
        double sccFee,
        double systemFee,
        double facilityTax
) {
    @JsonProperty("total")
    public double total() {
        return sccFee + systemFee + facilityTax;
    }
}
