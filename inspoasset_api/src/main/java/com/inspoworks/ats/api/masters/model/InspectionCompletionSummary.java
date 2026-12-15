package com.inspoworks.ats.api.masters.model;

public class InspectionCompletionSummary {
    private long totalInRange;
    private long completed;

    public InspectionCompletionSummary(long totalInRange, long completed) {
        this.totalInRange = totalInRange;
        this.completed = completed;
    }
    public long getTotalInRange() { return totalInRange; }
    public long getCompleted() { return completed; }
}
