package com.wirebuyer.eveindy_backend.plan.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.UUID;

@Entity
@Table(name = "buy_prints", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"plan_id", "blueprint_id"})
})
public class BuyPrintEntity {
    @JsonIgnore
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private PlanEntity plan;

    @Column(name = "blueprint_id", nullable = false)
    private int blueprintID;

    public BuyPrintEntity() {
    }

    public BuyPrintEntity(PlanEntity plan, int blueprintID) {
        this.plan = plan;
        this.blueprintID = blueprintID;
    }

    public UUID getId() {
        return id;
    }

    public PlanEntity getPlan() {
        return plan;
    }

    public int getBlueprintID() {
        return blueprintID;
    }
}
