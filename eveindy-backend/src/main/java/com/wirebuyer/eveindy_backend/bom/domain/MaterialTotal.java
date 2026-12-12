package com.wirebuyer.eveindy_backend.bom.domain;

// volume: packaged m3 of one unit
public record MaterialTotal(int materialTypeID, String materialName, int groupID, double volume, long quantity) {
    public MaterialTotal add(MaterialTotal other) {
        return new MaterialTotal(
                materialTypeID, materialName, groupID, volume,
                quantity + other.quantity);
    }
}
