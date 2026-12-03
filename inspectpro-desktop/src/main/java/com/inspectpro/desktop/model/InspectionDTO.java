package com.inspectpro.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class InspectionDTO {
    private Long id;
    private String type;
    private Double mileage;
    private Double fuelLevel;
    private String gpsCoords;
    private String agentSignaturePath;
    private String clientSignaturePath;
    private String notes;
    private String createdAt;
    private List<DamageDTO> damages = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Double getMileage() { return mileage; }
    public void setMileage(Double mileage) { this.mileage = mileage; }
    public Double getFuelLevel() { return fuelLevel; }
    public void setFuelLevel(Double fuelLevel) { this.fuelLevel = fuelLevel; }
    public String getGpsCoords() { return gpsCoords; }
    public void setGpsCoords(String gpsCoords) { this.gpsCoords = gpsCoords; }
    public String getAgentSignaturePath() { return agentSignaturePath; }
    public void setAgentSignaturePath(String agentSignaturePath) { this.agentSignaturePath = agentSignaturePath; }
    public String getClientSignaturePath() { return clientSignaturePath; }
    public void setClientSignaturePath(String clientSignaturePath) { this.clientSignaturePath = clientSignaturePath; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public List<DamageDTO> getDamages() { return damages; }
    public void setDamages(List<DamageDTO> damages) { this.damages = damages == null ? new ArrayList<>() : damages; }
}
