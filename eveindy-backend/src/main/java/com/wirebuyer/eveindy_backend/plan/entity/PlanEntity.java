package com.wirebuyer.eveindy_backend.plan.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.wirebuyer.eveindy_backend.security.entity.EveUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@Entity
@Table(name = "plan", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "name"})
})
public class PlanEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private EveUser user;

    @NotBlank
    @Size(max = 75)
    @Column(length = 75, nullable = false)
    private String name;

    @Size(max = 100)
    @Column(length = 100)
    private String description;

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
}
