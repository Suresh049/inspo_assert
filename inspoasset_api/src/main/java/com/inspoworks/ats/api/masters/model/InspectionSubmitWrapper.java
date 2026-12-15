package com.inspoworks.ats.api.masters.model;
import java.util.List;

public class InspectionSubmitWrapper {

    private String code;
    private String message;
    private Inspection data;
    private List<InspectionResponseItem> responses;
    private String serviceType;
    private List<String> serviceTypes;
    private List<String> availableSpare;
    private List<SpareDetail> spares;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Inspection getData() { return data; }
    public void setData(Inspection data) { this.data = data; }

    public List<InspectionResponseItem> getResponses() { return responses; }
    public void setResponses(List<InspectionResponseItem> responses) { this.responses = responses; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public List<String> getServiceTypes() { return serviceTypes; }
    public void setServiceTypes(List<String> serviceTypes) { this.serviceTypes = serviceTypes; }

    public List<String> getAvailableSpare() { return availableSpare; }
    public void setAvailableSpare(List<String> availableSpare) { this.availableSpare = availableSpare; }

    public List<SpareDetail> getSpares() { return spares; }
    public void setSpares(List<SpareDetail> spares) { this.spares = spares; }
}
