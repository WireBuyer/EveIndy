package com.wirebuyer.eveindy_backend.industry.domain;

import java.util.Map;

public record IndustryEffect(
        Map<Integer, Double> groupBonuses,
        Map<Integer, Double> categoryBonuses,
        double defaultBonus,
        double highsecFactor,
        double lowsecFactor,
        double nullsecFactor
) {}
