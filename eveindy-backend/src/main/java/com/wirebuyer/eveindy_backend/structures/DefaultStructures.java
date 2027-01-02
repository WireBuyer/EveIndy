package com.wirebuyer.eveindy_backend.structures;

import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.industry.domain.SolarSystems;
import com.wirebuyer.eveindy_backend.industry.domain.StructureTypes;
import com.wirebuyer.eveindy_backend.structures.domain.StructureConfig;

import java.util.Set;

// the structure used for a job when the user hasn't chosen one
public final class DefaultStructures {
    private static final StructureConfig JITA_STATION =
            new StructureConfig(StructureTypes.STATION, SolarSystems.JITA, 0.0, Set.of());
    // stations in Jita have no laboratories, so science jobs use a system that has one
    private static final StructureConfig SOBASEKI_STATION =
            new StructureConfig(StructureTypes.STATION, SolarSystems.SOBASEKI, 0.0, Set.of());
    // reactions can't run in stations or high sec
    private static final StructureConfig AMAMAKE_ATHANOR =
            new StructureConfig(StructureTypes.ATHANOR, SolarSystems.AMAMAKE, 0.0, Set.of());

    private DefaultStructures() {}

    public static StructureConfig get(Activity activity) {
        return switch (activity) {
            case MANUFACTURING -> JITA_STATION;
            case RESEARCH_MATERIAL, RESEARCH_TIME, COPYING, INVENTION -> SOBASEKI_STATION;
            case REACTION -> AMAMAKE_ATHANOR;
        };
    }
}
