package com.wirebuyer.eveindy_backend.pricing.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.wirebuyer.eveindy_backend.pricing.MarketHub;
import com.wirebuyer.eveindy_backend.pricing.PriceSource;
import com.wirebuyer.eveindy_backend.security.entity.EveUser;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.UUID;

@Entity
@Table(name = "pricing_profiles",uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "name"})
})
public class PricingProfileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // delete profiles when the database deletes the user
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private EveUser user;

    @NotBlank
    @Size(max = 75)
    @Column(nullable = false, length = 75)
    private String name;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "market_hub", nullable = false)
    private MarketHub marketHub;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "default_purchase_price_source", nullable = false)
    private PriceSource defaultPurchasePriceSource;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "default_sale_price_source", nullable = false)
    private PriceSource defaultSalePriceSource;

    public PricingProfileEntity() {
    }

    public PricingProfileEntity(EveUser user) {
        this.user = user;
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

    public MarketHub getMarketHub() {
        return marketHub;
    }

    public void setMarketHub(MarketHub marketHub) {
        this.marketHub = marketHub;
    }

    public PriceSource getDefaultPurchasePriceSource() {
        return defaultPurchasePriceSource;
    }

    public void setDefaultPurchasePriceSource(PriceSource defaultPurchasePriceSource) {
        this.defaultPurchasePriceSource = defaultPurchasePriceSource;
    }

    public PriceSource getDefaultSalePriceSource() {
        return defaultSalePriceSource;
    }

    public void setDefaultSalePriceSource(PriceSource defaultSalePriceSource) {
        this.defaultSalePriceSource = defaultSalePriceSource;
    }

}
