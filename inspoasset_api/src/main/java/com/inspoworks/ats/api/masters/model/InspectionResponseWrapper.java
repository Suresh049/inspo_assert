package com.inspoworks.ats.api.masters.model;
import java.util.List;

public class InspectionResponseWrapper {

    private String code;
    private String message;
    private List<InspectionResponseItem> data;

   
    private String serviceType;
    private List<ServiceTypeDetail> serviceTypes;
    private List<String> availableSpare;
    private List<SpareDetail> spares;

 
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public List<InspectionResponseItem> getData() { return data; }
    public void setData(List<InspectionResponseItem> data) { this.data = data; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public List<String> getAvailableSpare() { return availableSpare; }
    public void setAvailableSpare(List<String> availableSpare) { this.availableSpare = availableSpare; }

    public List<SpareDetail> getSpares() { return spares; }
    public void setSpares(List<SpareDetail> spares) { this.spares = spares; }

    public List<ServiceTypeDetail> getServiceTypes() {
        return serviceTypes;
    }

    public void setServiceTypes(List<ServiceTypeDetail> serviceTypes) {
        this.serviceTypes = serviceTypes;
    }
}
