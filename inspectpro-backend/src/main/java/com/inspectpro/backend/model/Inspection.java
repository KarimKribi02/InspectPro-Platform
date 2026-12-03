package com.inspectpro.backend.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "inspections")
public class Inspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InspectionType type;

    private Integer mileage;

    private Integer fuelLevel;

    private String gpsCoords;

    private String agentSignaturePath;

    private String clientSignaturePath;

    @Column(columnDefinition = "TEXT")
    private String notes;

    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "agent_id")
    private User agent;

    @OneToMany(mappedBy = "inspection", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Damage> damages = new ArrayList<>();

    public enum InspectionType {
        CHECK_IN,
        CHECK_OUT
    }

    public Inspection() {
    }

    public Inspection(Long id, InspectionType type, Integer mileage, Integer fuelLevel,
                      String gpsCoords, String agentSignaturePath, String clientSignaturePath,
                      String notes, LocalDateTime createdAt, Contract contract, User agent,
                      List<Damage> damages) {
        this.id = id;
        this.type = type;
        this.mileage = mileage;
        this.fuelLevel = fuelLevel;
        this.gpsCoords = gpsCoords;
        this.agentSignaturePath = agentSignaturePath;
        this.clientSignaturePath = clientSignaturePath;
        this.notes = notes;
        this.createdAt = createdAt;
        this.contract = contract;
        this.agent = agent;
        this.damages = damages != null ? damages : new ArrayList<>();
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public InspectionType getType() { return type; }
    public void setType(InspectionType type) { this.type = type; }

    public Integer getMileage() { return mileage; }
    public void setMileage(Integer mileage) { this.mileage = mileage; }

    public Integer getFuelLevel() { return fuelLevel; }
    public void setFuelLevel(Integer fuelLevel) { this.fuelLevel = fuelLevel; }

    public String getGpsCoords() { return gpsCoords; }
    public void setGpsCoords(String gpsCoords) { this.gpsCoords = gpsCoords; }

    public String getAgentSignaturePath() { return agentSignaturePath; }
    public void setAgentSignaturePath(String agentSignaturePath) { this.agentSignaturePath = agentSignaturePath; }

    public String getClientSignaturePath() { return clientSignaturePath; }
    public void setClientSignaturePath(String clientSignaturePath) { this.clientSignaturePath = clientSignaturePath; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Contract getContract() { return contract; }
    public void setContract(Contract contract) { this.contract = contract; }

    public User getAgent() { return agent; }
    public void setAgent(User agent) { this.agent = agent; }

    public List<Damage> getDamages() { return damages; }
    public void setDamages(List<Damage> damages) { this.damages = damages; }
}
