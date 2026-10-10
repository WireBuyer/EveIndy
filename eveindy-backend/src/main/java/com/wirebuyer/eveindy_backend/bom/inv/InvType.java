package com.wirebuyer.eveindy_backend.bom.inv;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity(name = "invTypes")
public class InvType {
    @Id
    @Column(name = "typeID")
    private Integer typeID;

    @Column(name = "groupID") private int groupID;

    @Column(name = "typeName") private String typeName;

    @Column(name = "volume") private double volume;

    @Column(name = "marketGroupID") private int marketGroupID;

    @Column(name = "iconID") private int iconID;

    protected InvType() {
    }

    public Integer getTypeID() {
        return typeID;
    }

    public int getGroupID() {
        return groupID;
    }

    public String getTypeName() {
        return typeName;
    }

    public double getVolume() {
        return volume;
    }

    public int getMarketGroupID() {
        return marketGroupID;
    }

    public int getIconID() {
        return iconID;
    }

    @Override
    public String toString() {
        return "InvType{" +
                "typeID=" + typeID +
                ", groupID=" + groupID +
                ", typeName='" + typeName + '\'' +
                ", volume=" + volume +
                ", marketGroupID=" + marketGroupID +
                ", iconID=" + iconID +
                '}';
    }
}
