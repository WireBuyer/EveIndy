package com.wirebuyer.eveindy_backend.bom.model;

public record IndustryActivityProduct(int typeID, int activityID, int productTypeID, int quantity,
                                      String blueprintName, String productName) {
}
