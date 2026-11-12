package com.wirebuyer.eveindy_backend.industry.repo;

import com.wirebuyer.eveindy_backend.industry.domain.BonusType;
import com.wirebuyer.eveindy_backend.industry.domain.EffectKey;
import com.wirebuyer.eveindy_backend.industry.domain.IndustryEffect;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static com.wirebuyer.eveindy_backend.industry.domain.Activity.*;

class IndustryRepositoryTests {
    private final IndustryRepository repository = new IndustryRepository(
            new DriverManagerDataSource("jdbc:sqlite:file:./src/main/resources/eve.db?mode=ro"));

    @Test
    void productionEffectsKeepGroupAndCategoryTargets() {
        var effects = repository.loadIndustryEffects();
        var equipment = effects.get(new EffectKey(43920, MANUFACTURING, BonusType.MATERIAL));
        assertThat(equipment.categoryBonuses()).containsEntry(7, 0.02);
        assertThat(equipment.highsecFactor()).isEqualTo(1.0);
        assertThat(equipment.lowsecFactor()).isEqualTo(1.9);
        assertThat(equipment.nullsecFactor()).isEqualTo(2.1);

        var frigates = effects.get(new EffectKey(37154, MANUFACTURING, BonusType.MATERIAL));
        assertThat(frigates.groupBonuses()).containsKey(25);
        assertThat(frigates.categoryBonuses()).isEmpty();

        var reaction = effects.get(new EffectKey(46484, REACTION, BonusType.TIME));
        assertThat(reaction.groupBonuses()).containsEntry(428, 0.2);
        assertThat(reaction.highsecFactor()).isEqualTo(0.0);
        assertThat(reaction.lowsecFactor()).isEqualTo(1.0);
        assertThat(reaction.nullsecFactor()).isEqualTo(1.1);
    }

    @Test
    void thukkerBonusesRemainSeparateForEachTargetFilter() {
        var rules = repository.loadIndustryEffects().get(new EffectKey(45548, MANUFACTURING, BonusType.MATERIAL));
        assertThat(rules.groupBonuses().get(873)).isCloseTo(0.037, within(1e-12));
        assertThat(rules.groupBonuses().get(536)).isCloseTo(0.02, within(1e-12));
        assertThat(rules.highsecFactor()).isEqualTo(0.1);
        assertThat(rules.lowsecFactor()).isEqualTo(1.9);
        assertThat(rules.nullsecFactor()).isEqualTo(0.1);
    }

    @Test
    void sameLoaderIncludesHullAndScienceEffectsButExcludesOutpostRigs() {
        var effects = repository.loadIndustryEffects();
        IndustryEffect hull = effects.get(new EffectKey(35827, MANUFACTURING, BonusType.MATERIAL));
        assertThat(hull.groupBonuses()).isEmpty();
        assertThat(hull.categoryBonuses()).isEmpty();
        assertThat(hull.defaultBonus()).isCloseTo(0.01, within(1e-12));
        assertThat(hull.highsecFactor()).isEqualTo(1.0);
        assertThat(hull.lowsecFactor()).isEqualTo(1.0);
        assertThat(hull.nullsecFactor()).isEqualTo(1.0);

        IndustryEffect science = effects.get(new EffectKey(43884, RESEARCH_MATERIAL, BonusType.COST));
        assertThat(science.groupBonuses()).isEmpty();
        assertThat(science.categoryBonuses()).isEmpty();
        assertThat(science.defaultBonus()).isCloseTo(0.12, within(1e-12));
        assertThat(science.highsecFactor()).isEqualTo(1.0);
        assertThat(science.lowsecFactor()).isEqualTo(1.9);
        assertThat(science.nullsecFactor()).isEqualTo(2.1);
        assertThat(effects.keySet()).noneMatch(key -> key.sourceTypeID() == 48025);
    }

    @Test
    void metadataIncludesTheProductCategory() {
        assertThat(repository.loadPrintMetadata())
                .filteredOn(print -> print.productGroupID() == 25)
                .isNotEmpty()
                .allSatisfy(print -> assertThat(print.productCategoryID()).isEqualTo(6));
    }
}
