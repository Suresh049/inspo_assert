package com.inspoworks.ats.api.reports.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Standard response envelope for all report endpoints.
 */
public class ReportResult {
    private String reportType;
    private String title;
    private Instant generatedDate;
    private ReportFilterDto filter;
    private List<Map<String, Object>> data;
    private Map<String, Object> summary;

    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Instant getGeneratedDate() { return generatedDate; }
    public void setGeneratedDate(Instant generatedDate) { this.generatedDate = generatedDate; }
    public ReportFilterDto getFilter() { return filter; }
    public void setFilter(ReportFilterDto filter) { this.filter = filter; }
    public List<Map<String, Object>> getData() { return data; }
    public void setData(List<Map<String, Object>> data) { this.data = data; }
    public Map<String, Object> getSummary() { return summary; }
    public void setSummary(Map<String, Object> summary) { this.summary = summary; }
}
