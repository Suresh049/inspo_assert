package com.inspoworks.ats.api.dto;

import java.util.Date;
public class RecentIncidentItem {
    private String incidentId;
    private String assetId;
    private String incidentType;
    private String status;
    private String issue;
    private Date createdOn;

    public RecentIncidentItem(String incidentId, String assetId, String incidentType,
                               String status, String issue, Date createdOn) {
        this.incidentId = incidentId;
        this.assetId = assetId;
        this.incidentType = incidentType;
        this.status = status;
        this.issue = issue;
        this.createdOn = createdOn;
    }
    public String getIncidentId() {
        return incidentId;
    }

    public void setIncidentId(String incidentId) {
        this.incidentId = incidentId;
    }

    public String getAssetId() {
        return assetId;
    }

    public void setAssetId(String assetId) {
        this.assetId = assetId;
    }

    public String getIncidentType() {
        return incidentType;
    }

    public void setIncidentType(String incidentType) {
        this.incidentType = incidentType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getIssue() {
        return issue;
    }

    public void setIssue(String issue) {
        this.issue = issue;
    }

    public Date getCreatedOn() {
        return createdOn;
    }

    public void setCreatedOn(Date createdOn) {
        this.createdOn = createdOn;
    }

  
   
}
