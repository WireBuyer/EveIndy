package com.wirebuyer.eveindy_backend.plan.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.wirebuyer.eveindy_backend.pricing.entity.PricingProfileEntity;
import com.wirebuyer.eveindy_backend.security.entity.EveUser;
import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "plan", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "name"})
})
public class PlanEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private EveUser user;

    @NotBlank
    @Size(max = 75)
    @Column(length = 75, nullable = false)
    private String name;

    @Size(max = 100)
    @Column(length = 100)
    private String description;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_manufacturing_structure_id", nullable = true)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private StructureEntity defaultManufacturingStructure;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "default_reaction_structure_id", nullable = true)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private StructureEntity defaultReactionStructure;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pricing_profile_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private PricingProfileEntity pricingProfile;

    @OneToMany(mappedBy = "plan", fetch = FetchType.LAZY,
            cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("blueprintID ASC")
    private List<RootPrintEntity> rootPrints = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "plan", fetch = FetchType.LAZY,
            cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BuyPrintEntity> buyPrints = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "plan", fetch = FetchType.LAZY,
            cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChildOverrideEntity> childOverrides = new ArrayList<>();

    public PlanEntity() {
    }

    public PlanEntity(EveUser user, String name, String description) {
        this.user = user;
        this.name = name;
        this.description = description;
    }

    public UUID getId() {
        return id;
    }

    public EveUser getUser() {
        return user;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<RootPrintEntity> getRootPrints() {
        return rootPrints;
    }

    public StructureEntity getDefaultManufacturingStructure() {
        return defaultManufacturingStructure;
    }

    public void setDefaultManufacturingStructure(StructureEntity defaultManufacturingStructure) {
        this.defaultManufacturingStructure = defaultManufacturingStructure;
    }

    public StructureEntity getDefaultReactionStructure() {
        return defaultReactionStructure;
    }

    public void setDefaultReactionStructure(StructureEntity defaultReactionStructure) {
        this.defaultReactionStructure = defaultReactionStructure;
    }

    public List<BuyPrintEntity> getBuyPrints() {
        return buyPrints;
    }

    public PricingProfileEntity getPricingProfile() {
        return pricingProfile;
    }

    public void setPricingProfile(PricingProfileEntity pricingProfile) {
        this.pricingProfile = pricingProfile;
    }

    public List<ChildOverrideEntity> getChildOverrides() {
        return childOverrides;
    }
}
