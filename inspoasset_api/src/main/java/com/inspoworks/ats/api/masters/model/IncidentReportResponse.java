package com.inspoworks.ats.api.masters.model;


import java.util.List;


import java.util.Map;

import com.inspoworks.ats.api.dto.RecentIncidentItem;

public class IncidentReportResponse {


     private IncidentTypeSummary      incidentTypeSummary;
    private Map<String, Long>        statusSummary;
    private List<IncidentReportItem> reportData;
    private List<RecentIncidentItem> recentData;

   

    public IncidentReportResponse(IncidentTypeSummary incidentTypeSummary,
                                   Map<String, Long> statusSummary,
                                   List<IncidentReportItem> reportData,
                                    List<RecentIncidentItem> recentData) {
        this.incidentTypeSummary = incidentTypeSummary;
        this.statusSummary       = statusSummary;
        this.reportData          = reportData;
         this.recentData = recentData;
    }
    
    public IncidentTypeSummary getIncidentTypeSummary() {
        return incidentTypeSummary;
    }

    public void setIncidentTypeSummary(IncidentTypeSummary incidentTypeSummary) {
        this.incidentTypeSummary = incidentTypeSummary;
    }

    public Map<String, Long> getStatusSummary() {
        return statusSummary;
    }

    public void setStatusSummary(Map<String, Long> statusSummary) {
        this.statusSummary = statusSummary;
    }

    public List<IncidentReportItem> getReportData() {
        return reportData;
    }

    public void setReportData(List<IncidentReportItem> reportData) {
        this.reportData = reportData;
    }

    public List<RecentIncidentItem> getRecentData() {
        return recentData;
    }

    public void setRecentData(List<RecentIncidentItem> recentData) {
        this.recentData = recentData;
    }
    
}