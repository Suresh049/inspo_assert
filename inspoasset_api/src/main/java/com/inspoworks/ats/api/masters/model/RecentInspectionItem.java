package com.inspoworks.ats.api.masters.model;

import java.util.Date;
public class RecentInspectionItem {
    private String inspectionId;
    private String assetId;
    private String status;
    private Date scheduledDate;
    private Date completedDate;
    private Date createdOn;

    public RecentInspectionItem(String inspectionId, String assetId, String status,
                                 Date scheduledDate, Date completedDate, Date createdOn) {
        this.inspectionId = inspectionId;
        this.assetId = assetId;
        this.status = status;
        this.scheduledDate = scheduledDate;
        this.completedDate = completedDate;
        this.createdOn = createdOn;
    }
    public String getInspectionId() { return inspectionId; }
    public String getAssetId() { return assetId; }
    public String getStatus() { return status; }
    public Date getScheduledDate() { return scheduledDate; }
    public Date getCompletedDate() { return completedDate; }
    public Date getCreatedOn() { return createdOn; }
}