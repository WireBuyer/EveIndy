package com.wirebuyer.eveindy_backend.structures.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.wirebuyer.eveindy_backend.security.entity.EveUser;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@BatchSize(size = 50)
@Table(name = "structure_profiles", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "name"})
})
public class StructureEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private EveUser user;

    @NotBlank
    @Size(max = 75)
    @Column(length = 75, nullable = false)
    private String name;

    @Column(name = "structure_type_id", nullable = false)
    private int structureTypeID;

    @NotBlank
    @Column(nullable = false)
    // TODO change to enum
    private String security;

    @NotNull
    @Column(name = "system_id", nullable = false)
    private Integer systemID;

    @Column(name = "tax_rate", nullable = false)
    private double taxRate = 0.0;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "structure_profile_rigs",
            joinColumns = @JoinColumn(name = "profile_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"profile_id", "rig_type_id"})
    )
    @Column(name = "rig_type_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Set<Integer> rigTypeIDs = new HashSet<>();

    public StructureEntity() {
    }

    public StructureEntity(EveUser user, String name, int structureTypeID, String security, int systemID) {
        this.user = user;
        this.name = name;
        this.structureTypeID = structureTypeID;
        this.security = security;
        this.systemID = systemID;
    }

    public UUID getId() {
        return id;
    }

    public EveUser getUser() {
        return user;
    }

    public void setUser(EveUser user) {
        this.user = user;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getStructureTypeID() {
        return structureTypeID;
    }

    public void setStructureTypeID(int structureTypeID) {
        this.structureTypeID = structureTypeID;
    }

    public String getSecurity() {
        return security;
    }

    public void setSecurity(String security) {
        this.security = security;
    }

    public Integer getSystemID() {
        return systemID;
    }

    public void setSystemID(Integer systemID) {
        this.systemID = systemID;
    }

    public double getTaxRate() {
        return taxRate;
    }

    public void setTaxRate(double taxRate) {
        this.taxRate = taxRate;
    }

    public Set<Integer> getRigTypeIDs() {
        return rigTypeIDs;
    }
}
