package com.wirebuyer.eveindy_backend.structures;

import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.industry.domain.BonusType;
import com.wirebuyer.eveindy_backend.industry.domain.Security;
import com.wirebuyer.eveindy_backend.industry.domain.StructureTypes;
import com.wirebuyer.eveindy_backend.structures.domain.StructureConfig;
import org.springframework.stereotype.Component;

@Component
public class StructureCalculator {
    private final IndustryCatalog industryCatalog;

    public StructureCalculator(IndustryCatalog industryCatalog) {
        this.industryCatalog = industryCatalog;
    }

    public StructureSettings calculate(StructureConfig structureConfig, Activity activity,
                                       int productGroupID, int productCategoryID) {
        // the system is optional, so fall back to the default one for this job
        int systemID = structureConfig.systemID() != null
                ? structureConfig.systemID()
                : DefaultStructures.get(activity).systemID();

        // TODO: reject stations with rigs when saving (StructureService.applySettings), then remove this check.
        //  Stations already saved with rigs need those rigs removed first
        // stations cannot use rigs but keep the tax rate in case there's a reduction
        if (structureConfig.structureTypeID() == StructureTypes.STATION) {
            return new StructureSettings(systemID, structureConfig.taxRate(), 1.0, 1.0, 1.0);
        }

        Security security = industryCatalog.getSystemSecurity(systemID);

        // apply structure hull bonuses
        int structureTypeID = structureConfig.structureTypeID();
        double materialModifier = 1.0 - industryCatalog.getBonus(structureTypeID, activity,
                BonusType.MATERIAL, productGroupID, productCategoryID, security);
        double timeModifier = 1.0 - industryCatalog.getBonus(structureTypeID, activity,
                BonusType.TIME, productGroupID, productCategoryID, security);
        double costModifier = 1.0 - industryCatalog.getBonus(structureTypeID, activity,
                BonusType.COST, productGroupID, productCategoryID, security);

        // apply rig bonuses
        for (int rigTypeID : structureConfig.rigTypeIDs()) {
            materialModifier *= 1.0 - industryCatalog.getBonus(rigTypeID, activity, BonusType.MATERIAL,
                    productGroupID, productCategoryID, security);
            timeModifier *= 1.0 - industryCatalog.getBonus(rigTypeID, activity, BonusType.TIME,
                    productGroupID, productCategoryID, security);
            costModifier *= 1.0 - industryCatalog.getBonus(rigTypeID, activity, BonusType.COST,
                    productGroupID, productCategoryID, security);
        }

        return new StructureSettings(systemID, structureConfig.taxRate(),
                materialModifier, timeModifier, costModifier);
    }
}
