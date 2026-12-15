package com.inspoworks.ats.api.masters.model;

public class InspectionReportItem {
    private String period;
    private long count;

    public InspectionReportItem(String period, long count) {
        this.period = period;
        this.count = count;
    }
    public String getPeriod() { return period; }
    public long getCount() { return count; }
}
