package com.wirebuyer.eveindy_backend.structures;

import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class StructureCalculator {
    // activity ids
    private static final int MANUFACTURING = 1;
    private static final int RESEARCH_TE = 3;
    private static final int RESEARCH_ME = 4;
    private static final int COPYING = 5;
    private static final int INVENTION = 8;
    private static final int REACTION = 11;

    // rig tier ids
    private static final int THUKKER = 52;
    private static final int T2 = 53;
    private static final int T1 = 54;

    // default settings
    private static final StructureSettings JITA_STATION =
            new StructureSettings(30000142, 0.0, 1.0, 1.0, 1.0);

    private final IndustryCatalog industryCatalog;

    public StructureCalculator(IndustryCatalog industryCatalog) {
        this.industryCatalog = industryCatalog;
    }

    public StructureSettings calculate(StructureEntity structureProfile, int activityID, int productGroupID) {
        if (structureProfile == null) {
            return JITA_STATION;
        }

        int systemID = structureProfile.getSystemID() == null ? JITA_STATION.systemID() : structureProfile.getSystemID();
        // structures cannot use rigs but keep the tax rate in case there's a reduction
        if (structureProfile.getStructureTypeID() == 0) {
            return new StructureSettings(systemID, structureProfile.getTaxRate(), 1.0, 1.0, 1.0);
        }

        String security = industryCatalog.getSystemSecurity(systemID);
        int structureTypeID = structureProfile.getStructureTypeID();
        Set<Integer> rigTypeIDs = structureProfile.getRigTypeIDs();

        double materialModifier = structureMaterialModifier(structureTypeID, activityID)
                * rigMaterialModifier(rigTypeIDs, security, activityID, productGroupID);
        double timeModifier = structureTimeModifier(structureTypeID, activityID)
                * rigTimeModifier(rigTypeIDs, security, activityID, productGroupID);
        double costModifier = structureCostModifier(structureTypeID, activityID)
                * rigCostModifier(rigTypeIDs, security, activityID);

        return new StructureSettings(systemID, structureProfile.getTaxRate(),
                materialModifier, timeModifier, costModifier);
    }

    // structure hull bonus for material reduction (only for manufacturing jobs)
    private double structureMaterialModifier(int structureTypeID, int activityID) {
        if (activityID != MANUFACTURING) {
            return 1.0;
        }
        return switch (structureTypeID) {
            case 35825, 35826, 35827 -> 0.99; // Raitaru, Azbel, Sotiyo
            default -> 1.0;
        };
    }

    // structure hull bonus for time reduction for jobs
    private double structureTimeModifier(int structureTypeID, int activityID) {
        return switch (activityID) {
            case MANUFACTURING, RESEARCH_TE, RESEARCH_ME, COPYING, INVENTION -> switch (structureTypeID) {
                case 35825 -> 0.85; // Raitaru
                case 35826 -> 0.80; // Azbel
                case 35827 -> 0.70; // Sotiyo
                default -> 1.0;
            };
            case REACTION -> structureTypeID == 35836 ? 0.75 : 1.0; // Tatara
            default -> 1.0;
        };
    }

    // structure hull bonus for cost reduction for jobs
    private double structureCostModifier(int structureTypeID, int activityID) {
        if (activityID != MANUFACTURING && !isScienceActivity(activityID)) {
            return 1.0;
        }
        return switch (structureTypeID) {
            case 35825 -> 0.97; // Raitaru
            case 35826 -> 0.96; // Azbel
            case 35827 -> 0.95; // Sotiyo
            default -> 1.0;
        };
    }

    // rig bonus for material reduction for production jobs
    private double rigMaterialModifier(Set<Integer> rigTypeIDs, String security,
                                       int activityID, int productGroupID) {
        double materialModifier = 1.0;
        if (activityID != MANUFACTURING && activityID != REACTION) { return materialModifier; }
        for (int rigTypeID : rigTypeIDs) {
            Integer tier = industryCatalog.getRigMetaGroupID(rigTypeID);
            if (tier == null) {
                continue;
            }
            double securityFactor = rigSecurityFactor(security, activityID, tier);
            if (securityFactor == 0.0) {
                continue;
            }

            if (industryCatalog.getRigAffectedGroups(rigTypeID, activityID, "material").contains(productGroupID)) {
                double reduction = rigMaterialReduction(tier, productGroupID);
                materialModifier *= 1.0 - reduction * securityFactor;
            }
        }

        return materialModifier;
    }

    // rig bonus for time
    private double rigTimeModifier(Set<Integer> rigTypeIDs, String security,
                                   int activityID, int productGroupID) {
        if (activityID != MANUFACTURING && activityID != REACTION && !isScienceActivity(activityID)) {
            return 1.0;
        }
        double timeModifier = 1.0;

        for (int rigTypeID : rigTypeIDs) {
            Integer tier = industryCatalog.getRigMetaGroupID(rigTypeID);
            if (tier == null) {
                continue;
            }
            double securityFactor = rigSecurityFactor(security, activityID, tier);
            if (securityFactor == 0.0) {
                continue;
            }

            boolean applies = isScienceActivity(activityID)
                    ? industryCatalog.hasScienceRigEffect(rigTypeID, activityID, "time")
                    : industryCatalog.getRigAffectedGroups(rigTypeID, activityID, "time").contains(productGroupID);
            if (applies) {
                double reduction = tier == T2 ? 0.24 : 0.20;
                timeModifier *= 1.0 - reduction * securityFactor;
            }
        }

        return timeModifier;
    }

    private double rigCostModifier(Set<Integer> rigTypeIDs, String security, int activityID) {
        if (!isScienceActivity(activityID)) {
            return 1.0;
        }
        double costModifier = 1.0;
        for (int rigTypeID : rigTypeIDs) {
            if (!industryCatalog.hasScienceRigEffect(rigTypeID, activityID, "cost")) {
                continue;
            }
            Integer tier = industryCatalog.getRigMetaGroupID(rigTypeID);
            if (tier == null || (tier != T1 && tier != T2)) {
                continue;
            }
            double securityFactor = rigSecurityFactor(security, activityID, tier);
            double reduction = tier == T2 ? 0.12 : 0.10;
            costModifier *= 1.0 - reduction * securityFactor;
        }
        return costModifier;
    }

    private boolean isScienceActivity(int activityID) {
        return switch (activityID) {
            case RESEARCH_TE, RESEARCH_ME, COPYING, INVENTION -> true;
            default -> false;
        };
    }

    private double rigMaterialReduction(int tier, int productGroupID) {
        return switch (tier) {
            case T1 -> 0.02;
            case T2 -> 0.024;
            case THUKKER -> productGroupID == 873 || productGroupID == 913 ? 0.037 : 0.02;
            default -> 0.0;
        };
    }

    private double rigSecurityFactor(String security, int activityID, int tier) {
        if (activityID == REACTION) {
            if (tier == THUKKER) {
                return 0.0;
            }
            return switch (security) {
                case "lowsec" -> 1.0;
                case "nullsec", "wormhole" -> 1.1;
                default -> 0.0;
            };
        }
        if (tier == THUKKER) {
            return switch (security) {
                case "lowsec" -> 1.9;
                case "highsec", "nullsec", "wormhole" -> 0.1;
                default -> 0.0;
            };
        }
        return switch (security) {
            case "highsec" -> 1.0;
            case "lowsec" -> 1.9;
            case "nullsec", "wormhole" -> 2.1;
            default -> 0.0;
        };
    }
}
