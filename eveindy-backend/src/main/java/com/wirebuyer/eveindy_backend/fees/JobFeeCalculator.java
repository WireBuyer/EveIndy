package com.wirebuyer.eveindy_backend.fees;

import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class JobFeeCalculator {
    private static final double SCC_BASE_RATE = 0.04;

    private final IndustryCatalog industryCatalog;

    public JobFeeCalculator(IndustryCatalog industryCatalog) {
        this.industryCatalog = industryCatalog;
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
            double adjustedPrice = industryCatalog.getAdjustedPrice(input.materialTypeID());
            estimatedValuePerPrint += input.baseQuantity() * (double) runs * adjustedPrice;
        }

        return estimatedValuePerPrint;
    }

    public JobFees calculateFees(double estimatedValuePerPrint, int prints,
                                 double systemIndex, double costModifier, double taxRate) {
        return new JobFees(
                Math.ceil(estimatedValuePerPrint * SCC_BASE_RATE) * prints,
                Math.ceil(estimatedValuePerPrint * systemIndex * costModifier) * prints,
                Math.ceil(estimatedValuePerPrint * taxRate) * prints);
    }
}
