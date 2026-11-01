package com.wirebuyer.eveindy_backend.plan.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.UUID;

// this is similar to the rootprints but without runs. makes it easier for differentiating between roots and child prints
@Entity
@Table(name = "child_prints", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"plan_id", "blueprint_id"})
})
public class ChildOverrideEntity {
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

    @Column(nullable = false)
    private int me;

    @Column(nullable = false)
    private int te;

    @Column(nullable = false)
    private int prints = 1;

    public ChildOverrideEntity() {
    }

    public ChildOverrideEntity(PlanEntity plan, int blueprintID) {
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

    public int getMe() {
        return me;
    }

    public void setMe(int me) {
        this.me = me;
    }

    public int getTe() {
        return te;
    }

    public void setTe(int te) {
        this.te = te;
    }

    public int getPrints() {
        return prints;
    }

    public void setPrints(int prints) {
        this.prints = prints;
    }
}
