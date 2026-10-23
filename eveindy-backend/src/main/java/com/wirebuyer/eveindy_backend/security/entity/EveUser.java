package com.wirebuyer.eveindy_backend.security.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "eve_users", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"eve_id", "character_owner_hash"})
})
public class EveUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "eve_id", nullable = false)
    private Long eveId;

    @JsonIgnore
    @Column(name = "character_owner_hash", nullable = false)
    private String characterOwnerHash;

    @Column(nullable = false)
    private String name;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    protected EveUser() {
    }

    public EveUser(Long eveId, String characterOwnerHash, String name) {
        this.eveId = eveId;
        this.characterOwnerHash = characterOwnerHash;
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public Long getEveId() {
        return eveId;
    }

    public String getCharacterOwnerHash() {
        return characterOwnerHash;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
