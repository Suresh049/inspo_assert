package com.inspoworks.ats.api.model;

public class DepreciationMethodStat {
    private String depreciationMethod;
    private Long count;
    private Double percentage;

    public DepreciationMethodStat() {}

    public DepreciationMethodStat(String depreciationMethod, Long count, Double percentage) {
        this.depreciationMethod = depreciationMethod;
        this.count = count;
        this.percentage = percentage;
    }

   
    public String getDepreciationMethod() { return depreciationMethod; }
    public void setDepreciationMethod(String depreciationMethod) { this.depreciationMethod = depreciationMethod; }
    public Long getCount() { return count; }
    public void setCount(Long count) { this.count = count; }
    public Double getPercentage() { return percentage; }
    public void setPercentage(Double percentage) { this.percentage = percentage; }

    
}