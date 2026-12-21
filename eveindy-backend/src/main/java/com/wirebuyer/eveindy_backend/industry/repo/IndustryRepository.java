package com.wirebuyer.eveindy_backend.industry.repo;

import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.industry.domain.MaterialInput;
import com.wirebuyer.eveindy_backend.industry.domain.PrintMetadata;
import com.wirebuyer.eveindy_backend.industry.domain.BonusType;
import com.wirebuyer.eveindy_backend.industry.domain.EffectKey;
import com.wirebuyer.eveindy_backend.industry.domain.IndustryEffect;
import com.wirebuyer.eveindy_backend.industry.domain.Security;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    public Map<Integer, Security> loadSystemSecurity() {
        return jdbcClient.sql("""
                SELECT solarSystemID,
                       CASE
                           WHEN regionID >= 11000000 AND regionID < 12000000 THEN 'WORMHOLE'
                           WHEN security >= 0.45 THEN 'HIGHSEC'
                           WHEN security > 0.0 THEN 'LOWSEC'
                           ELSE 'NULLSEC'
                       END AS securityCategory
                FROM mapSolarSystems
                """).query(rows -> {
                    Map<Integer, Security> systemSecurity = new HashMap<>();
                    while (rows.next()) {
                        systemSecurity.put(rows.getInt("solarSystemID"),
                                Security.valueOf(rows.getString("securityCategory")));
                    }
                    return systemSecurity;
                });
    }

    public List<PrintMetadata> loadPrintMetadata() {
        return jdbcClient.sql("""
                SELECT p.typeID AS blueprintID,
                       p.productTypeID AS productID,
                       prod.groupID AS productGroupID,
                       pg.categoryID AS productCategoryID,
                       p.activityID,
                       bp.typeName AS blueprintName,
                       prod.typeName AS productName,
                       prod.packagedVolume AS productVolume,
                       p.quantity AS outputPerRun,
                       a.time AS activityTime
                FROM industryActivityProducts p
                JOIN industryActivity a ON a.typeID = p.typeID AND a.activityID = p.activityID
                JOIN invTypes bp ON bp.typeID = p.typeID
                JOIN invTypes prod ON prod.typeID = p.productTypeID
                JOIN invGroups pg ON pg.groupID = prod.groupID
                WHERE p.activityID IN (1, 11)
                  AND bp.published = 1
                  AND prod.published = 1
                """).query((rows, rowNum) -> new PrintMetadata(
                        rows.getInt("blueprintID"),
                        rows.getInt("productID"),
                        rows.getInt("productGroupID"),
                        rows.getInt("productCategoryID"),
                        Activity.fromId(rows.getInt("activityID")),
                        rows.getString("blueprintName"),
                        rows.getString("productName"),
                        rows.getDouble("productVolume"),
                        rows.getLong("outputPerRun"),
                        rows.getLong("activityTime"))).list();
    }

    // blueprints that can be researched for ME or TE
    public Set<Integer> loadResearchableBlueprintIDs() {
        return Set.copyOf(jdbcClient.sql("""
                SELECT typeID
                FROM industryActivity
                WHERE activityID IN (3, 4)
                """).query(Integer.class).list());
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

    public Map<EffectKey, IndustryEffect> loadIndustryEffects() {
        // Hulls store multipliers directly; rig effects identify their percentage attribute in modifierInfo.
        return jdbcClient.sql("""
                WITH bonusAttributes AS (
                    SELECT te.typeID,
                           json_extract(j.value, '$.modifiedAttributeID') AS affectedAttributeID,
                           json_extract(j.value, '$.modifyingAttributeID') AS valueAttributeID
                    FROM dgmTypeEffects te
                    JOIN dgmEffects e ON e.effectID = te.effectID
                    JOIN json_each(e.modifierInfo) j
                    WHERE json_extract(j.value, '$.domain') = 'structureID'
                      AND json_extract(j.value, '$.func') = 'ItemModifier'
                      AND json_extract(j.value, '$.operation') = 6
                )
                SELECT s.typeID AS sourceTypeID,
                       CASE s.activityName
                           WHEN 'manufacturing' THEN 1
                           WHEN 'researchTime' THEN 3
                           WHEN 'researchMaterial' THEN 4
                           WHEN 'copying' THEN 5
                           WHEN 'invention' THEN 8
                           WHEN 'reaction' THEN 11
                       END AS activityID,
                       UPPER(s.modifierType) AS bonusType,
                       s.filterID,
                       fg.groupID AS targetGroupID,
                       fc.categoryID AS targetCategoryID,
                       CASE WHEN b.valueAttributeID IS NULL
                            THEN 1.0 - COALESCE(v.valueFloat, v.valueInt)
                            ELSE -COALESCE(v.valueFloat, v.valueInt) / 100.0
                       END AS baseBonus,
                       CASE WHEN b.valueAttributeID IS NULL THEN 1.0
                            ELSE COALESCE(hs.valueFloat, hs.valueInt, 0.0)
                       END AS highsecFactor,
                       CASE WHEN b.valueAttributeID IS NULL THEN 1.0
                            ELSE COALESCE(ls.valueFloat, ls.valueInt, 0.0)
                       END AS lowsecFactor,
                       CASE WHEN b.valueAttributeID IS NULL THEN 1.0
                            ELSE COALESCE(ns.valueFloat, ns.valueInt, 0.0)
                       END AS nullsecFactor
                FROM indModifierSources s
                JOIN invTypes t ON t.typeID = s.typeID
                LEFT JOIN bonusAttributes b
                       ON b.typeID = s.typeID AND b.affectedAttributeID = s.dogmaAttributeID
                LEFT JOIN dgmTypeAttributes v
                       ON v.typeID = s.typeID
                      AND v.attributeID = COALESCE(b.valueAttributeID, s.dogmaAttributeID)
                LEFT JOIN dgmTypeAttributes hs
                       ON hs.typeID = s.typeID AND hs.attributeID = 2355
                LEFT JOIN dgmTypeAttributes ls
                       ON ls.typeID = s.typeID AND ls.attributeID = 2356
                LEFT JOIN dgmTypeAttributes ns
                       ON ns.typeID = s.typeID AND ns.attributeID = 2357
                LEFT JOIN indTargetFilterGroups fg ON fg.targetFilterID = s.filterID
                LEFT JOIN indTargetFilterCategories fc ON fc.targetFilterID = s.filterID
                WHERE t.published = 1
                  AND t.groupID <> 1984
                """).query(rows -> {
                    Map<EffectKey, IndustryEffect> effects = new HashMap<>();
                    while (rows.next()) {
                        int activityID = rows.getInt("activityID");
                        if (rows.wasNull()) {
                            throw new IllegalStateException("Unknown industry activity for source "
                                    + rows.getInt("sourceTypeID"));
                        }
                        var key = new EffectKey(rows.getInt("sourceTypeID"), Activity.fromId(activityID),
                                BonusType.valueOf(rows.getString("bonusType")));
                        double bonus = rows.getDouble("baseBonus");
                        if (rows.wasNull() || !Double.isFinite(bonus)) {
                            throw new IllegalStateException("Missing industry bonus value for " + key);
                        }
                        double highsecFactor = rows.getDouble("highsecFactor");
                        double lowsecFactor = rows.getDouble("lowsecFactor");
                        double nullsecFactor = rows.getDouble("nullsecFactor");
                        var effect = effects.computeIfAbsent(key, ignored -> new IndustryEffect(
                                new HashMap<>(), new HashMap<>(), 0.0,
                                highsecFactor, lowsecFactor, nullsecFactor));
                        if (rows.getObject("filterID") == null) {
                            effects.put(key, new IndustryEffect(effect.groupBonuses(),
                                    effect.categoryBonuses(), bonus,
                                    highsecFactor, lowsecFactor, nullsecFactor));
                        } else {
                            Integer groupID = (Integer) rows.getObject("targetGroupID");
                            Integer categoryID = (Integer) rows.getObject("targetCategoryID");
                            if (groupID != null) effect.groupBonuses().put(groupID, bonus);
                            if (categoryID != null) effect.categoryBonuses().put(categoryID, bonus);
                        }
                    }
                    effects.replaceAll((key, effect) -> new IndustryEffect(
                            Map.copyOf(effect.groupBonuses()), Map.copyOf(effect.categoryBonuses()),
                            effect.defaultBonus(), effect.highsecFactor(),
                            effect.lowsecFactor(), effect.nullsecFactor()));
                    return Map.copyOf(effects);
                });
    }

    public List<MaterialInput> loadMaterialInputs() {
        return jdbcClient.sql("""
                SELECT m.typeID AS blueprintID,
                       m.activityID,
                       m.materialTypeID,
                       mat.typeName AS materialName,
                       mat.groupID,
                       mat.packagedVolume AS volume,
                       m.quantity AS baseQuantity
                FROM industryActivityMaterials m
                JOIN invTypes bp ON bp.typeID = m.typeID
                JOIN invTypes mat ON mat.typeID = m.materialTypeID
                WHERE m.activityID IN (1, 11)
                  AND bp.published = 1
                  AND mat.published = 1
                """).query((rows, rowNum) -> new MaterialInput(
                        rows.getInt("blueprintID"),
                        Activity.fromId(rows.getInt("activityID")),
                        rows.getInt("materialTypeID"),
                        rows.getString("materialName"),
                        rows.getInt("groupID"),
                        rows.getDouble("volume"),
                        rows.getLong("baseQuantity"))).list();
    }
}
