package com.wirebuyer.eveindy_backend.bom.model;

public record IndustryActivityMaterial(int typeID, int activityID, int materialTypeID, int quantity,
                                       String materialName) {
}
