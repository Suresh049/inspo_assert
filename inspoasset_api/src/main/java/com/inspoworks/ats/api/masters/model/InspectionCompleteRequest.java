
package com.inspoworks.ats.api.masters.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonAlias;
import java.util.List;

import lombok.Data;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
public class InspectionCompleteRequest {
    private String inspectionId;
    private String formId;
    @JsonAlias({"spareIds"})
    @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
    private List<String> spareId;
    // private String serviceTypeId;
    private List<InspectionResponseDTO> responses;

  
    private List<Map<String, Object>> spares;

    
    private List<String> serviceTypeId;
    public String getInspectionId() {
        return inspectionId;
    }

    public void setInspectionId(String inspectionId) {
        this.inspectionId = inspectionId;
    }

    public String getFormId() {
        return formId;
    }

    public void setFormId(String formId) {
        this.formId = formId;
    }

    public List<InspectionResponseDTO> getResponses() { return responses; }  
    public void setResponses(List<InspectionResponseDTO> responses) { this.responses = responses; }  

    public List<String> getSpareId() {
        return spareId;
    }

    public void setSpareId(List<String> spareId) {
        this.spareId = spareId;
    }

    public List<Map<String, Object>> getSpares() { return spares; }
    public void setSpares(List<Map<String, Object>> spares) { this.spares = spares; }

    public List<String> getServiceTypeId() { return serviceTypeId; }
    public void setServiceTypeId(List<String> serviceTypeId) { this.serviceTypeId = serviceTypeId; }
    // public String getServiceTypeId() {
    //     return serviceTypeId;
    // }

    // public void setServiceTypeId(String serviceTypeId) {
    //     this.serviceTypeId = serviceTypeId;
    // }
}