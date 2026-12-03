package com.inspectpro.mobile.model;

public class Damage {
    private Long id;
    private String zone;
    private String severity;
    private String description;
    private String photoPath;

    public Damage() {}

    public Damage(String zone, String severity, String description, String photoPath) {
        this.zone = zone;
        this.severity = severity;
        this.description = description;
        this.photoPath = photoPath;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }
}

