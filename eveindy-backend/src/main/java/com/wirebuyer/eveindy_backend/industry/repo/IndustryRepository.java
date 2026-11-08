package com.wirebuyer.eveindy_backend.industry.repo;

import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.industry.domain.RigEffect;
import com.wirebuyer.eveindy_backend.industry.domain.ScienceRigEffect;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class IndustryRepository {
    private final JdbcClient jdbcClient;

    public IndustryRepository(@Qualifier("sde") DataSource dataSource) {
        this.jdbcClient = JdbcClient.create(dataSource);
    }

    public Map<String, Integer> loadSystemIDsByName() {
        return jdbcClient.sql("""
                SELECT solarSystemName, solarSystemID
                FROM mapSolarSystems
                """).query(rows -> {
                    Map<String, Integer> systemIDs = new HashMap<>();
                    while (rows.next()) {
                        systemIDs.put(rows.getString("solarSystemName"), rows.getInt("solarSystemID"));
                    }
                    return systemIDs;
                });
    }

    public Map<Integer, String> loadSystemSecurity() {
        return jdbcClient.sql("""
                SELECT solarSystemID,
                       CASE
                           WHEN regionID >= 11000000 AND regionID < 12000000 THEN 'wormhole'
                           WHEN security >= 0.45 THEN 'highsec'
                           WHEN security > 0.0 THEN 'lowsec'
                           ELSE 'nullsec'
                       END AS securityCategory
                FROM mapSolarSystems
                """).query(rows -> {
                    Map<Integer, String> systemSecurity = new HashMap<>();
                    while (rows.next()) {
                        systemSecurity.put(rows.getInt("solarSystemID"), rows.getString("securityCategory"));
                    }
                    return systemSecurity;
                });
    }

    public List<PrintMetadata> loadPrintMetadata() {
        return jdbcClient.sql("""
                SELECT p.typeID AS blueprintID,
                       p.productTypeID AS productID,
                       prod.groupID AS productGroupID,
                       p.activityID,
                       bp.typeName AS blueprintName,
                       prod.typeName AS productName,
                       p.quantity AS outputPerRun,
                       a.time AS activityTime
                FROM industryActivityProducts p
                JOIN industryActivity a ON a.typeID = p.typeID AND a.activityID = p.activityID
                JOIN invTypes bp ON bp.typeID = p.typeID
                JOIN invTypes prod ON prod.typeID = p.productTypeID
                WHERE p.activityID IN (1, 11)
                  AND bp.published = 1
                  AND prod.published = 1
                """).query(PrintMetadata.class).list();
    }

    public Map<Integer, String> loadRigNames() {
        return jdbcClient.sql("""
                SELECT t.typeID, t.typeName
                FROM invTypes t
                JOIN invGroups g ON g.groupID = t.groupID
                WHERE g.categoryID = 66
                  AND g.groupName LIKE '%Rig%'
                  AND t.published = 1
                """).query(rows -> {
                    Map<Integer, String> rigNames = new HashMap<>();
                    while (rows.next()) {
                        rigNames.put(rows.getInt("typeID"), rows.getString("typeName"));
                    }
                    return rigNames;
                });
    }

    public List<RigEffect> loadRigEffects() {
        return jdbcClient.sql("""
                SELECT r.rigTypeID,
                       CASE r.activityKey
                           WHEN 'manufacturing' THEN 1
                           WHEN 'reaction' THEN 11
                       END AS activityID,
                       r.bonusType,
                       r.productGroupID,
                       m.metaGroupID
                FROM rigAffectedProductGroups r
                JOIN invMetaTypes m ON m.typeID = r.rigTypeID
                JOIN invTypes t ON t.typeID = r.rigTypeID
                WHERE t.published = 1
                  AND r.activityKey IN ('manufacturing', 'reaction')
                  AND r.bonusType IN ('material', 'time')
                """).query(RigEffect.class).list();
    }

    public List<ScienceRigEffect> loadScienceRigEffects() {
        return jdbcClient.sql("""
                SELECT DISTINCT r.rigTypeID,
                       CASE r.activityKey
                           WHEN 'research_time' THEN 3
                           WHEN 'research_material' THEN 4
                           WHEN 'copying' THEN 5
                           WHEN 'invention' THEN 8
                       END AS activityID,
                       r.bonusType,
                       m.metaGroupID
                FROM rigIndustryModifierSources r
                JOIN invTypes t ON t.typeID = r.rigTypeID
                JOIN invMetaTypes m ON m.typeID = r.rigTypeID
                WHERE t.published = 1
                  AND m.metaGroupID IN (53, 54)
                  AND r.activityKey IN ('research_time', 'research_material', 'copying', 'invention')
                  AND r.bonusType IN ('time', 'cost')
                """).query(ScienceRigEffect.class).list();
    }

    public List<MaterialInput> loadMaterialInputs() {
        return jdbcClient.sql("""
                SELECT m.typeID AS blueprintID,
                       m.activityID,
                       m.materialTypeID,
                       mat.typeName AS materialName,
                       mat.groupID,
                       m.quantity AS baseQuantity
                FROM industryActivityMaterials m
                JOIN invTypes bp ON bp.typeID = m.typeID
                JOIN invTypes mat ON mat.typeID = m.materialTypeID
                WHERE m.activityID IN (1, 11)
                  AND bp.published = 1
                  AND mat.published = 1
                """).query(MaterialInput.class).list();
    }
}
