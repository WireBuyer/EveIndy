package com.wirebuyer.eveindy_backend.plan.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.wirebuyer.eveindy_backend.structures.entity.StructureEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.UUID;

@Entity
@Table(name = "root_prints", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"plan_id", "blueprint_id"})
})
public class RootPrintEntity {
    @JsonIgnore
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // TODO: consider removing the mapping on this side
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private PlanEntity plan;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "structure_id", nullable = true)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private StructureEntity structure;

    @Column(name = "blueprint_id", nullable = false)
    private int blueprintID;

    @Column(nullable = false)
    private int me;

    @Column(nullable = false)
    private int te;

    @Column(nullable = false)
    private int runs;

    @Column(nullable = false)
    private int prints;

    public RootPrintEntity() {
    }

    public UUID getId() {
        return id;
    }

    public PlanEntity getPlan() {
        return plan;
    }

    public void setPlan(PlanEntity plan) {
        this.plan = plan;
    }

    public StructureEntity getStructure() {
        return structure;
    }

    public void setStructure(StructureEntity structure) {
        this.structure = structure;
    }

    public int getBlueprintID() {
        return blueprintID;
    }

    public void setBlueprintID(int blueprintID) {
        this.blueprintID = blueprintID;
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

    public int getRuns() {
        return runs;
    }

    public void setRuns(int runs) {
        this.runs = runs;
    }

    public int getPrints() {
        return prints;
    }

    public void setPrints(int prints) {
        this.prints = prints;
    }
}
