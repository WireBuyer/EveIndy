package com.wirebuyer.eveindy_backend.bom.domain;

public record MaterialTotal(int materialTypeID, String materialName, int groupID, long quantity) {
    public MaterialTotal add(MaterialTotal other) {
        return new MaterialTotal(
                materialTypeID, materialName, groupID,
                quantity + other.quantity);
    }
}
