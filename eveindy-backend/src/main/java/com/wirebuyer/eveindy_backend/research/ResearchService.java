package com.wirebuyer.eveindy_backend.research;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.wirebuyer.eveindy_backend.fees.JobFeeCalculator;
import com.wirebuyer.eveindy_backend.fees.JobFees;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.SystemIndices;
import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.research.dto.ResearchRequest;
import com.wirebuyer.eveindy_backend.research.dto.ResearchResultDto;
import com.wirebuyer.eveindy_backend.structures.DefaultStructures;
import com.wirebuyer.eveindy_backend.structures.StructureCalculator;
import com.wirebuyer.eveindy_backend.structures.StructureSettings;

import java.time.Duration;

@Service
public class ResearchService {
    // research times for the simplest blueprints, by level
    private static final int[] SECONDS_BY_LEVEL = {0, 105, 250, 595, 1414, 3360, 8000, 19000, 45255, 107700, 256000};

    private final IndustryCatalog industryCatalog;
    private final StructureCalculator structureCalculator;
    private final JobFeeCalculator jobFeeCalculator;
    private final SystemIndices systemIndices;

    public ResearchService(IndustryCatalog industryCatalog, StructureCalculator structureCalculator,
                           JobFeeCalculator jobFeeCalculator, SystemIndices systemIndices) {
        this.industryCatalog = industryCatalog;
        this.structureCalculator = structureCalculator;
        this.jobFeeCalculator = jobFeeCalculator;
        this.systemIndices = systemIndices;
    }

    public ResearchResultDto calculateResearch(ResearchRequest researchRequest) {
        PrintMetadata printMetadata = industryCatalog.getPrintMetadata(researchRequest.blueprintID());
        if (printMetadata == null || printMetadata.researchTime() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This blueprint cannot be researched");
        }
        int meSeconds = SECONDS_BY_LEVEL[researchRequest.meTarget()] - SECONDS_BY_LEVEL[researchRequest.meCurrent()];
        // each TE level is worth 2%
        int teSeconds = SECONDS_BY_LEVEL[researchRequest.teTarget() / 2]
                - SECONDS_BY_LEVEL[researchRequest.teCurrent() / 2];
        StructureSettings meStructure = structureCalculator.calculate(
                DefaultStructures.get(Activity.RESEARCH_MATERIAL), Activity.RESEARCH_MATERIAL,
                printMetadata.productGroupID(), printMetadata.productCategoryID());
        StructureSettings teStructure = structureCalculator.calculate(
                DefaultStructures.get(Activity.RESEARCH_TIME), Activity.RESEARCH_TIME,
                printMetadata.productGroupID(), printMetadata.productCategoryID());

        return new ResearchResultDto(
                formatTime(calculateTime(printMetadata, meSeconds, meStructure)),
                calculateFees(printMetadata, Activity.RESEARCH_MATERIAL, meSeconds, meStructure),
                formatTime(calculateTime(printMetadata, teSeconds, teStructure)),
                calculateFees(printMetadata, Activity.RESEARCH_TIME, teSeconds, teStructure));
    }

    // TODO: temporary, return seconds and format them in the frontend
    private static String formatTime(long totalSeconds) {
        Duration time = Duration.ofSeconds(totalSeconds);
        String text = "";
        if (time.toDaysPart() > 0) text += time.toDaysPart() + "d ";
        if (time.toHoursPart() > 0) text += time.toHoursPart() + "h ";
        if (time.toMinutesPart() > 0) text += time.toMinutesPart() + "m ";
        if (time.toSecondsPart() > 0) text += time.toSecondsPart() + "s";
        return text.isEmpty() ? "0s" : text.strip();
    }

    // TODO: add skills
    // seconds with no skills
    private long calculateTime(PrintMetadata printMetadata, int seconds, StructureSettings structure) {
        // multiply before dividing, or tiny decimal errors get rounded up to an extra second
        double baseSeconds = (double) printMetadata.researchTime() * seconds / SECONDS_BY_LEVEL[1];
        return (long) Math.ceil(baseSeconds * structure.timeModifier());
    }

    private JobFees calculateFees(PrintMetadata printMetadata, Activity activity, int seconds,
                                  StructureSettings structure) {
        Double systemIndex = systemIndices.get(structure.systemID(), activity);
        if (systemIndex == null) {
            throw new IllegalStateException("Missing system cost index for system ID: "
                    + structure.systemID() + ", activity: " + activity);
        }
        double materialsValue = jobFeeCalculator.estimateProductionValue(
                industryCatalog.getMaterialInputs(printMetadata.blueprintID(), printMetadata.activity()), 1);
        // research is charged on 2% of the materials value, scaled by level like the time
        double jobValue = materialsValue * 0.02 * seconds / SECONDS_BY_LEVEL[1];
        return jobFeeCalculator.calculateFees(jobValue, 1, systemIndex,
                structure.costModifier(), structure.taxRate(), JobFeeCalculator.RESEARCH_SCC_RATE);
    }

}
