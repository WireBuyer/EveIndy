package com.wirebuyer.eveindy_backend.bom.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity(name = "invTypes")
public class InvType {
    @Id
    @Column(name = "typeID")
    private Integer typeID;

    @Column(name = "groupID") private Integer groupID;

    @Column(name = "typeName") private String typeName;

    @Column(name = "volume") private Double volume;

    @Column(name = "marketGroupID") private Integer marketGroupID;

    @Column(name = "iconID") private Integer iconID;

    protected InvType() {
    }

    public Integer getTypeID() {
        return typeID;
    }

    public Integer getGroupID() {
        return groupID;
    }

    public String getTypeName() {
        return typeName;
    }

    public Double getVolume() {
        return volume;
    }

    public Integer getMarketGroupID() {
        return marketGroupID;
    }

    public Integer getIconID() {
        return iconID;
    }

    @Override
    public String toString() {
        return typeName + ", typeID=" + typeID;
    }
}
