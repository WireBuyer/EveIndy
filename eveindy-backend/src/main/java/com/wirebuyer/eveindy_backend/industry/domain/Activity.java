package com.wirebuyer.eveindy_backend.industry.domain;

import com.fasterxml.jackson.annotation.JsonValue;

public enum Activity {
    MANUFACTURING(1),
    RESEARCH_TIME(3),
    RESEARCH_MATERIAL(4),
    COPYING(5),
    INVENTION(8),
    REACTION(11);

    private final int id;

    Activity(int id) {
        this.id = id;
    }

    public static Activity fromId(int id) {
        return switch (id) {
            case 1 -> MANUFACTURING;
            case 3 -> RESEARCH_TIME;
            case 4 -> RESEARCH_MATERIAL;
            case 5 -> COPYING;
            case 8 -> INVENTION;
            case 11 -> REACTION;
            default -> throw new IllegalArgumentException("Unknown activity ID: " + id);
        };
    }

    // this is a temporary solution to make this still work with the frontend (expects IDs)
    @JsonValue
    public int id() {
        return id;
    }
}
