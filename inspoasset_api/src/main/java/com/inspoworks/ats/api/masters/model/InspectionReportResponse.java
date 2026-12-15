package com.inspoworks.ats.api.masters.model;

import java.util.List;
import java.util.Map;
public class InspectionReportResponse {
    private InspectionCompletionSummary completionSummary;
    private Map<String, Long> statusSummary;
    private List<InspectionReportItem> reportData;
    private List<RecentInspectionItem> recentData;
    private Map<String, Long> typeSummary;

    public InspectionReportResponse(InspectionCompletionSummary completionSummary,
                                     Map<String, Long> statusSummary,
                                     List<InspectionReportItem> reportData,
                                     List<RecentInspectionItem> recentData) {
        this.completionSummary = completionSummary;
        this.statusSummary = statusSummary;
        this.reportData = reportData;
        this.recentData = recentData;
    }
    public InspectionCompletionSummary getCompletionSummary() { return completionSummary; }
    public Map<String, Long> getStatusSummary() { return statusSummary; }
    public List<InspectionReportItem> getReportData() { return reportData; }
    public List<RecentInspectionItem> getRecentData() { return recentData; }
    public Map<String, Long> getTypeSummary() {
        return typeSummary;
    }
    public void setTypeSummary(Map<String, Long> typeSummary) {
        this.typeSummary = typeSummary;
    }


}
