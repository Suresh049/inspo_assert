package com.inspoworks.ats.api.masters.model;

public class ServiceTypeDetail {
    private String serviceTypeId;
    private String serviceType;         

    public ServiceTypeDetail() {}
    public ServiceTypeDetail(String serviceTypeId, String serviceType) {
        this.serviceTypeId = serviceTypeId;
        this.serviceType   = serviceType;
    }

    public String getServiceTypeId() { return serviceTypeId; }
    public void setServiceTypeId(String serviceTypeId) { this.serviceTypeId = serviceTypeId; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }
}