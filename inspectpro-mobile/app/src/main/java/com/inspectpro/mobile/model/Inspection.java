package com.inspectpro.mobile.model;

import java.util.List;

public class Inspection {
    private Long id;
    private String type; // CHECK_IN / CHECK_OUT
    private Integer mileage;
    private Integer fuelLevel;
    private String gpsCoords;
    private String agentSignaturePath;
    private String clientSignaturePath;
    private String notes;
    private Contract contract;
    private User agent;
    private List<Damage> damages;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Integer getMileage() { return mileage; }
    public void setMileage(Integer mileage) { this.mileage = mileage; }
    public Integer getFuelLevel() { return fuelLevel; }
    public void setFuelLevel(Integer fuelLevel) { this.fuelLevel = fuelLevel; }
    public String getGpsCoords() { return gpsCoords; }
    public void setGpsCoords(String gpsCoords) { this.gpsCoords = gpsCoords; }
    public String getAgentSignaturePath() { return agentSignaturePath; }
    public void setAgentSignaturePath(String p) { this.agentSignaturePath = p; }
    public String getClientSignaturePath() { return clientSignaturePath; }
    public void setClientSignaturePath(String p) { this.clientSignaturePath = p; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Contract getContract() { return contract; }
    public void setContract(Contract contract) { this.contract = contract; }
    public User getAgent() { return agent; }
    public void setAgent(User agent) { this.agent = agent; }
    public List<Damage> getDamages() { return damages; }
    public void setDamages(List<Damage> damages) { this.damages = damages; }
}

