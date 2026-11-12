package com.wirebuyer.eveindy_backend.structures;

import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.industry.domain.BonusType;
import com.wirebuyer.eveindy_backend.industry.domain.Security;
import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;
import org.springframework.stereotype.Component;

@Component
public class StructureCalculator {
    // default settings
    private static final StructureSettings JITA_STATION =
            new StructureSettings(30000142, 0.0, 1.0, 1.0, 1.0);

    private final IndustryCatalog industryCatalog;

    public StructureCalculator(IndustryCatalog industryCatalog) {
        this.industryCatalog = industryCatalog;
    }

    public StructureSettings calculate(StructureEntity structureProfile, Activity activity,
                                       int productGroupID, int productCategoryID) {
        if (structureProfile == null) {
            return JITA_STATION;
        }

        int systemID = structureProfile.getSystemID() == null ? JITA_STATION.systemID() : structureProfile.getSystemID();
        // stations cannot use rigs but keep the tax rate in case there's a reduction
        if (structureProfile.getStructureTypeID() == 0) {
            return new StructureSettings(systemID, structureProfile.getTaxRate(), 1.0, 1.0, 1.0);
        }

        Security security = industryCatalog.getSystemSecurity(systemID);

        // apply structure hull bonuses
        int structureTypeID = structureProfile.getStructureTypeID();
        double materialModifier = 1.0 - industryCatalog.getBonus(structureTypeID, activity,
                BonusType.MATERIAL, productGroupID, productCategoryID, security);
        double timeModifier = 1.0 - industryCatalog.getBonus(structureTypeID, activity,
                BonusType.TIME, productGroupID, productCategoryID, security);
        double costModifier = 1.0 - industryCatalog.getBonus(structureTypeID, activity,
                BonusType.COST, productGroupID, productCategoryID, security);

        // apply rig bonuses
        for (int rigTypeID : structureProfile.getRigTypeIDs()) {
            materialModifier *= 1.0 - industryCatalog.getBonus(rigTypeID, activity, BonusType.MATERIAL,
                    productGroupID, productCategoryID, security);
            timeModifier *= 1.0 - industryCatalog.getBonus(rigTypeID, activity, BonusType.TIME,
                    productGroupID, productCategoryID, security);
            costModifier *= 1.0 - industryCatalog.getBonus(rigTypeID, activity, BonusType.COST,
                    productGroupID, productCategoryID, security);
        }

        return new StructureSettings(systemID, structureProfile.getTaxRate(),
                materialModifier, timeModifier, costModifier);
    }
}
