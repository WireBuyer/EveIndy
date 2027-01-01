package com.wirebuyer.eveindy_backend.fees;

import com.wirebuyer.eveindy_backend.industry.AdjustedPrices;
import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class JobFeeCalculator {
    public static final double PRODUCTION_SCC_RATE = 0.04;
    public static final double RESEARCH_SCC_RATE = 0.02;

    private final AdjustedPrices adjustedPrices;

    public JobFeeCalculator(AdjustedPrices adjustedPrices) {
        this.adjustedPrices = adjustedPrices;
    }

    public double estimateProductionValue(List<MaterialInput> inputs, long runs) {
        double estimatedValuePerPrint = 0.0;
        // TODO: add an error logger here for missing adjusted prices. sometimes the api is bugged
        // for now just default to 0
        // if (adjustedPrice == null) {
        //     throw new IllegalStateException("Missing adjusted price for material type ID: "
        //             + input.materialTypeID() + ", blueprint ID: " + input.blueprintID());
        //     }
        for (MaterialInput input : inputs) {
            double adjustedPrice = adjustedPrices.get(input.materialTypeID());
            estimatedValuePerPrint += input.baseQuantity() * (double) runs * adjustedPrice;
        }

        return estimatedValuePerPrint;
    }

    public JobFees calculateFees(double estimatedValuePerPrint, int prints,
                                 double systemIndex, double costModifier, double taxRate, double sccRate) {
        return new JobFees(
                Math.ceil(estimatedValuePerPrint * sccRate) * prints,
                Math.ceil(estimatedValuePerPrint * systemIndex * costModifier) * prints,
                Math.ceil(estimatedValuePerPrint * taxRate) * prints);
    }
}
