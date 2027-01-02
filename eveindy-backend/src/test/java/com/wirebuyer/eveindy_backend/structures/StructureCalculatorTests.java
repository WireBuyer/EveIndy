package com.wirebuyer.eveindy_backend.structures;

import com.wirebuyer.eveindy_backend.bom.dto.BomNodeDto;
import com.wirebuyer.eveindy_backend.fees.JobFees;
import com.wirebuyer.eveindy_backend.esi.EsiDataRefresher.EsiDataFile;
import com.wirebuyer.eveindy_backend.industry.IndustryCatalog;
import com.wirebuyer.eveindy_backend.industry.SystemIndices;
import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.industry.domain.BonusType;
import com.wirebuyer.eveindy_backend.industry.domain.Security;
import com.wirebuyer.eveindy_backend.industry.domain.SolarSystems;
import com.wirebuyer.eveindy_backend.industry.repo.IndustryRepository;
import com.wirebuyer.eveindy_backend.structures.domain.StructureConfig;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static com.wirebuyer.eveindy_backend.industry.domain.Activity.*;
import static com.wirebuyer.eveindy_backend.industry.domain.Security.*;

class StructureCalculatorTests {
    private static IndustryCatalog catalog;
    private static StructureCalculator calculator;
    private static Map<Integer, Security> systems;

    @BeforeAll
    static void loadReferenceData() throws IOException {
        var repository = new IndustryRepository(
                new DriverManagerDataSource("jdbc:sqlite:file:../sde/eve.db?mode=ro"));
        catalog = new IndustryCatalog(repository);
        calculator = new StructureCalculator(catalog);
        systems = repository.loadSystemSecurity();
    }

    @Test
    void bonusLookupMatchesGroupsOrCategoriesAndDefaultsToNoBonus() {
        assertThat(catalog.getBonus(43920, MANUFACTURING, BonusType.MATERIAL, 38, 7, HIGHSEC))
                .isCloseTo(0.02, within(1e-12));
        assertThat(catalog.getBonus(37154, MANUFACTURING, BonusType.MATERIAL, 25, 6, HIGHSEC))
                .isCloseTo(0.02, within(1e-12));
        assertThat(catalog.getBonus(37154, MANUFACTURING, BonusType.MATERIAL, 26, 6, HIGHSEC)).isEqualTo(0.0);
        assertThat(catalog.getBonus(37154, RESEARCH_MATERIAL, BonusType.MATERIAL, 25, 6, HIGHSEC)).isEqualTo(0.0);
        assertThat(catalog.getBonus(-1, MANUFACTURING, BonusType.MATERIAL, 25, 6, HIGHSEC)).isEqualTo(0.0);
        assertThat(catalog.getBonus(48025, MANUFACTURING, BonusType.TIME, 38, 7, HIGHSEC)).isEqualTo(0.0);
        assertThat(catalog.getBonus(35827, MANUFACTURING, BonusType.MATERIAL, -1, -1, HIGHSEC))
                .isCloseTo(0.01, within(1e-12));
        assertThat(catalog.getBonus(37180, MANUFACTURING, BonusType.MATERIAL, 38, 7, HIGHSEC)).isEqualTo(0.0);
    }

    @Test
    void sotiyoHullAndMatchingShipRigAreAppliedOnce() {
        var plain = calculator.calculate(structure(35827, HIGHSEC), MANUFACTURING, 25, 6);
        assertThat(plain.materialModifier()).isCloseTo(0.99, within(1e-12));
        assertThat(plain.timeModifier()).isCloseTo(0.70, within(1e-12));
        assertThat(plain.costModifier()).isCloseTo(0.95, within(1e-12));

        var fitted = calculator.calculate(structure(35827, HIGHSEC, 37180), MANUFACTURING, 25, 6);
        assertThat(fitted.materialModifier()).isCloseTo(0.9702, within(1e-12));
        assertThat(fitted.timeModifier()).isCloseTo(0.56, within(1e-12));
        assertThat(fitted.costModifier()).isCloseTo(0.95, within(1e-12));
    }

    @Test
    void thukkerCapitalAndOrdinaryBonusesUseDatabaseSecurityFactors() {
        for (Security security : Security.values()) {
            var structure = structure(35827, security, 45548);
            double expectedCapital = security == LOWSEC ? 0.920403 : 0.986337;
            double expectedOrdinary = security == LOWSEC ? 0.95238 : 0.98802;
            assertThat(catalog.getBonus(45548, MANUFACTURING, BonusType.MATERIAL, 873, 17, security))
                    .isCloseTo(security == LOWSEC ? 0.0703 : 0.0037, within(1e-12));
            assertThat(catalog.getBonus(45548, MANUFACTURING, BonusType.MATERIAL, 334, 17, security))
                    .isCloseTo(security == LOWSEC ? 0.038 : 0.002, within(1e-12));
            assertThat(calculator.calculate(structure, MANUFACTURING, 873, 17).materialModifier())
                    .as("capital components in %s", security)
                    .isCloseTo(expectedCapital, within(1e-12));
            assertThat(calculator.calculate(structure, MANUFACTURING, 913, 17).materialModifier())
                    .as("advanced capital components in %s", security)
                    .isCloseTo(expectedCapital, within(1e-12));
            assertThat(calculator.calculate(structure, MANUFACTURING, 536, 17).materialModifier())
                    .as("ordinary structure components in %s", security)
                    .isCloseTo(expectedOrdinary, within(1e-12));
            assertThat(calculator.calculate(structure, MANUFACTURING, 334, 17).materialModifier())
                    .as("construction components in %s", security)
                    .isCloseTo(expectedOrdinary, within(1e-12));
            assertThat(calculator.calculate(structure, MANUFACTURING, 964, 17).materialModifier())
                    .as("hybrid tech components in %s", security)
                    .isCloseTo(expectedOrdinary, within(1e-12));
        }
    }

    @Test
    void standardRigSecurityFactorsStillApply() {
        var expected = Map.of(HIGHSEC, 0.9702, LOWSEC, 0.95238,
                NULLSEC, 0.94842, WORMHOLE, 0.94842);
        expected.forEach((security, material) -> {
            var structure = structure(35827, security, 37180);
            assertThat(calculator.calculate(structure, MANUFACTURING, 25, 6).materialModifier())
                    .as("%s", security).isCloseTo(material, within(1e-12));
        });
    }

    @Test
    void scienceBonusesUseTheSameLookupWithoutProductRestrictions() {
        assertThat(catalog.getBonus(43884, RESEARCH_MATERIAL, BonusType.COST, -1, -1, HIGHSEC))
                .isCloseTo(0.12, within(1e-12));
        var expectedTimes = Map.of(HIGHSEC, 0.532, LOWSEC, 0.3808,
                NULLSEC, 0.3472, WORMHOLE, 0.3472);
        var expectedCosts = Map.of(HIGHSEC, 0.836, LOWSEC, 0.7334,
                NULLSEC, 0.7106, WORMHOLE, 0.7106);
        expectedTimes.forEach((security, time) -> {
            var structure = structure(35827, security, 43884, 43882);
            var settings = calculator.calculate(structure, RESEARCH_MATERIAL, -1, -1);
            assertThat(settings.materialModifier()).isEqualTo(1.0);
            assertThat(settings.timeModifier()).as("%s", security).isCloseTo(time, within(1e-12));
            assertThat(settings.costModifier()).as("%s", security)
                    .isCloseTo(expectedCosts.get(security), within(1e-12));
        });
    }

    @Test
    void reactionRigUsesReactionSecurityFactors() {
        var expected = Map.of(HIGHSEC, 0.75, LOWSEC, 0.60,
                NULLSEC, 0.585, WORMHOLE, 0.585);
        expected.forEach((security, time) -> {
            var structure = structure(35836, security, 46484);
            var settings = calculator.calculate(structure, REACTION, 428, 17);
            assertThat(settings.timeModifier()).as("%s", security).isCloseTo(time, within(1e-12));
            assertThat(settings.materialModifier()).isEqualTo(1.0);
            assertThat(settings.costModifier()).isEqualTo(1.0);
        });
    }

    @Test
    void stationAndDefaultSettingsRetainTheirBehavior() {
        var defaultSettings = calculator.calculate(DefaultStructures.get(MANUFACTURING), MANUFACTURING, 25, 6);
        assertThat(defaultSettings.systemID()).isEqualTo(30000142);
        assertThat(defaultSettings.materialModifier()).isEqualTo(1.0);

        var station = new StructureConfig(0, systemIn(LOWSEC), 0.03, Set.of(37180));
        var settings = calculator.calculate(station, MANUFACTURING, 25, 6);
        assertThat(settings.taxRate()).isEqualTo(0.03);
        assertThat(settings.materialModifier()).isEqualTo(1.0);
        assertThat(settings.timeModifier()).isEqualTo(1.0);
        assertThat(settings.costModifier()).isEqualTo(1.0);
    }

    @Test
    void missingSystemFallsBackToTheDefaultForTheJob() {
        // a Raitaru, a Tatara and a station, all without a system
        for (int typeID : new int[]{35825, 35836, 0}) {
            var noSystem = new StructureConfig(typeID, null, 0.0, Set.of());
            assertThat(calculator.calculate(noSystem, REACTION, 428, 17).systemID()).isEqualTo(SolarSystems.AMAMAKE);
            assertThat(calculator.calculate(noSystem, MANUFACTURING, 25, 6).systemID()).isEqualTo(SolarSystems.JITA);
            assertThat(calculator.calculate(noSystem, RESEARCH_TIME, 25, 6).systemID())
                    .isEqualTo(SolarSystems.SOBASEKI);
        }
        // a system the user set is kept
        var inAmarr = new StructureConfig(35836, SolarSystems.AMARR, 0.0, Set.of());
        assertThat(calculator.calculate(inAmarr, REACTION, 428, 17).systemID()).isEqualTo(SolarSystems.AMARR);
    }

    @Test
    void hardcodedIdsMatchTheGameDatabase() {
        assertThat(catalog.getSystemName(SolarSystems.JITA)).isEqualTo("Jita");
        assertThat(catalog.getSystemName(SolarSystems.SOBASEKI)).isEqualTo("Sobaseki");
        assertThat(catalog.getSystemName(SolarSystems.AMARR)).isEqualTo("Amarr");
        assertThat(catalog.getSystemName(SolarSystems.AMAMAKE)).isEqualTo("Amamake");

        var reaction = DefaultStructures.get(REACTION);
        assertThat(catalog.getStructureName(reaction.structureTypeID())).isEqualTo("Athanor");
        assertThat(catalog.getSystemSecurity(reaction.systemID())).isEqualTo(LOWSEC);
    }

    @Test
    void activityNameJsonIndexKeysLoadAsActivitiesAndMaterialsRemainAccessible() throws IOException {
        var mapper = JsonMapper.builder().build();
        var resource = new ClassPathResource("esi-data/system_indices.json");
        EsiDataFile<Map<Integer, Map<String, Double>>> raw;
        EsiDataFile<Map<Integer, Map<Activity, Double>>> loaded;
        try (var input = resource.getInputStream()) {
            raw = mapper.readValue(input, new TypeReference<>() {});
        }
        try (var input = resource.getInputStream()) {
            loaded = mapper.readValue(input, new TypeReference<>() {});
        }
        var systemIndices = new SystemIndices();
        systemIndices.replace(loaded.data());
        var system = raw.data().entrySet().iterator().next();
        for (Activity activity : Activity.values()) {
            assertThat(systemIndices.get(system.getKey(), activity))
                    .isEqualTo(system.getValue().get(activity.name()));
        }
        var metadata = catalog.getPrintMetadataForProduct(587);
        assertThat(metadata.activity()).isEqualTo(MANUFACTURING);
        assertThat(catalog.getMaterialInputs(metadata.blueprintID(), MANUFACTURING))
                .isNotEmpty()
                .allSatisfy(input -> {
                    assertThat(input.blueprintID()).isEqualTo(metadata.blueprintID());
                    assertThat(input.activity()).isEqualTo(MANUFACTURING);
                });
        assertThat(catalog.getMaterialInputs(metadata.blueprintID(), REACTION)).isEmpty();
    }

    @Test
    void activityDtoFieldIsTheActivityName() {
        var mapper = JsonMapper.builder().build();
        for (Activity activity : Activity.values()) {
            var dto = new BomNodeDto(1, 2, activity, "Blueprint", "Product", 1.0, 10, 20,
                    1, 1, 1, 1, 60, new JobFees(0.0, 0.0, 0.0), null);
            var json = mapper.readTree(mapper.writeValueAsString(dto));
            assertThat(json.get("activity").asString()).isEqualTo(activity.name());
        }
    }

    private static StructureConfig structure(int typeID, Security security, Integer... rigTypeIDs) {
        return new StructureConfig(typeID, systemIn(security), 0.0, Set.of(rigTypeIDs));
    }

    private static int systemIn(Security security) {
        return systems.entrySet().stream()
                .filter(entry -> entry.getValue() == security)
                .map(Map.Entry::getKey).findFirst().orElseThrow();
    }
}
