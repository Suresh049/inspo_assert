package com.inspoworks.ats.api.masters.model;

public class IncidentTypeSummary {
    private long scheduled;
    private long nonScheduled;

    public IncidentTypeSummary(long scheduled, long nonScheduled) {
        this.scheduled    = scheduled;
        this.nonScheduled = nonScheduled;
    }

    public long getScheduled() {
        return scheduled;
    }

    public void setScheduled(long scheduled) {
        this.scheduled = scheduled;
    }

    public long getNonScheduled() {
        return nonScheduled;
    }

    public void setNonScheduled(long nonScheduled) {
        this.nonScheduled = nonScheduled;
    }
  
}
