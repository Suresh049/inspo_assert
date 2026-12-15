package com.inspoworks.ats.api.dto;


import java.util.List;

public class CreateInspectionFromIncidentRequest {
    private String incidentId;
    private List<String> formIds;

    public String getIncidentId() { return incidentId; }
    public void setIncidentId(String incidentId) { this.incidentId = incidentId; }
    public List<String> getFormIds() { return formIds; }
    public void setFormIds(List<String> formIds) { this.formIds = formIds; }
}
