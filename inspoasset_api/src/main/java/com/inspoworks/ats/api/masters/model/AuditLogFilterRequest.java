package com.inspoworks.ats.api.masters.model;

public class AuditLogFilterRequest {

    private String startDate; // ISO 8601 string, e.g. 2026-06-24T00:00:00.000Z
    private String endDate;
    private String userId;
    private String action;
    private String entityType;
    private String entityId;
     private String search;  
    private int page = 1;
    private int pageSize = 10;

    // getters and setters

    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }

    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }

    public int getPageSize() { return pageSize; }
    public void setPageSize(int pageSize) { this.pageSize = pageSize; }

    public String getSearch() { return search; }
    public void setSearch(String search) { this.search = search; }
}