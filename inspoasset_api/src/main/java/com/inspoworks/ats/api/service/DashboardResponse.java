package com.inspoworks.ats.api.service;

import java.util.List;
import java.util.Map;
import com.inspoworks.ats.api.masters.model.IncidentReportItem;
import com.inspoworks.ats.api.dto.RecentIncidentItem;
import com.inspoworks.ats.api.masters.model.IncidentTypeSummary;

public class DashboardResponse {

    private IncidentTypeSummary  typeSummary;
    private Map<String, Long>    statusSummary;
    private List<IncidentReportItem>   reportData;
    private List<RecentIncidentItem>   recentIncidents;

    public DashboardResponse(
            IncidentTypeSummary typeSummary,
            Map<String, Long> statusSummary,
            List<IncidentReportItem> reportData,
            List<RecentIncidentItem> recentIncidents) {
        this.typeSummary     = typeSummary;
        this.statusSummary   = statusSummary;
        this.reportData      = reportData;
        this.recentIncidents = recentIncidents;
    }

    public IncidentTypeSummary getTypeSummary() {
        return typeSummary;
    }

    public void setTypeSummary(IncidentTypeSummary typeSummary) {
        this.typeSummary = typeSummary;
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

    public List<RecentIncidentItem> getRecentIncidents() {
        return recentIncidents;
    }

    public void setRecentIncidents(List<RecentIncidentItem> recentIncidents) {
        this.recentIncidents = recentIncidents;
    }

  
}
