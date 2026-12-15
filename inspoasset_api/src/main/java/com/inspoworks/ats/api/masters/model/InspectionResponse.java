package com.inspoworks.ats.api.masters.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.inspoworks.ats.api.model.FileResponse;

import java.util.Arrays;
import java.util.Map;
@Entity
@Table(name = "tbl_inspection_response")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InspectionResponse {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "response_id")
    private String responseId;

    @Column(name = "inspection_id", nullable = false)
    private String inspectionId;

    @Column(name = "form_id", nullable = false)
    private String formId;
    
    @Column(name = "form_item_id", nullable = false)
    private String formItemId;

    @Column(name = "value_str", length = 1000)
    @JsonIgnore
    private String valueStr;

    @Column(name = "value_num")
    private Double valueNum;

    @Column(name = "pass_fail")
    private Boolean passFail;

    @Column(name = "photo_url", length = 500)
    @JsonIgnore
    private String photoUrl;

    @Column(name = "reason", length = 1000)
    private String reason;

    // @Column(name = "available_spare", length = 255)
    // private String availableSpare;

    @Column(name = "service_type", length = 255)
    @JsonIgnore
    private String serviceType;

    @Column(name = "available_spare", length = 255)
    @JsonIgnore  
    private String availableSpare; 

    @Transient
    @JsonProperty("availableSpare") 
    public List<String> getAvailableSpareList() {
        if (availableSpare == null || availableSpare.isBlank()) return List.of();
        return Arrays.asList(availableSpare.split(","));
    }

    // public void setAvailableSpareList(List<String> spares) {
    //     this.availableSpare = (spares == null || spares.isEmpty()) 
    //         ? null 
    //         : String.join(",", spares);
    // }
    @Transient
    @JsonProperty("availableSpareNames")
    private List<String> availableSpareNames;


    public List<String> getAvailableSpareNames() { return availableSpareNames; }
    public void setAvailableSpareNames(List<String> availableSpareNames) { this.availableSpareNames = availableSpareNames; }

    @Transient
    private String mediaUrl;

    @Transient
    private List<String> url;

    @Transient
    private List<String> fileId;


    @Transient
    private List<FileResponse> filedata; 

    public List<FileResponse> getFiledata() {
        return filedata;
    }
    public void setFiledata(List<FileResponse> filedata) {
        this.filedata = filedata;
    }
    public String getResponseId() { return responseId; }
    public void setResponseId(String responseId) { this.responseId = responseId; }

    public String getInspectionId() { return inspectionId; }
    public void setInspectionId(String inspectionId) { this.inspectionId = inspectionId; }

    public String getFormItemId() { return formItemId; }
    public void setFormItemId(String formItemId) { this.formItemId = formItemId; }

    @JsonIgnore
    public String getValueStr() { return valueStr; }
    public void setValueStr(String valueStr) { this.valueStr = valueStr; }

    public Double getValueNum() { return valueNum; }
    public void setValueNum(Double valueNum) { this.valueNum = valueNum; }

    public Boolean getPassFail() { return passFail; }
    public void setPassFail(Boolean passFail) { this.passFail = passFail; }

    @JsonIgnore
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
        this.mediaUrl = photoUrl;
    }

    @JsonIgnore
    public String getMediaUrl() {
        return mediaUrl != null ? mediaUrl : photoUrl;
    }

    public void setMediaUrl(String mediaUrl) {
        this.mediaUrl = mediaUrl;
        this.photoUrl = mediaUrl;
    }

    public List<String> getUrl() {
        if (url != null && !url.isEmpty()) {
            return url;
        }
        List<String> resolved = new ArrayList<>();
        Object value = getValue();
        if (value instanceof String valueString) {
            String trimmed = valueString.trim();
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                String inner = trimmed.substring(1, trimmed.length() - 1).trim();
                if (!inner.isEmpty()) {
                    String[] parts = inner.split(",");
                    for (String part : parts) {
                        String cleaned = part.trim();
                        if (cleaned.startsWith("\"") && cleaned.endsWith("\"") && cleaned.length() >= 2) {
                            cleaned = cleaned.substring(1, cleaned.length() - 1);
                        }
                        if (!cleaned.isBlank()) {
                            resolved.add(cleaned);
                        }
                    }
                }
            } else if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                resolved.add(trimmed);
            }
        }
        if (resolved.isEmpty()) {
            String first = getMediaUrl();
            if (first != null && !first.isBlank()) {
                resolved.add(first.trim());
            }
        }
        return resolved;
    }

    public void setUrl(List<String> url) {
        this.url = url;
        this.fileId = url;
        if (url == null || url.isEmpty()) {
            this.photoUrl = null;
            this.mediaUrl = null;
            return;
        }
        String first = url.get(0);
        this.photoUrl = first;
        this.mediaUrl = first;
    }

    public List<String> getFileId() {
        if (fileId != null && !fileId.isEmpty()) {
            return fileId;
        }
        return getUrl();
    }

    public void setFileId(List<String> fileId) {
        this.fileId = fileId;
        setUrl(fileId);
    }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    // public String getAvailableSpare() { return availableSpare; }
    // public void setAvailableSpare(String availableSpare) { this.availableSpare = availableSpare; }

@JsonIgnore
public String getAvailableSpare() { return availableSpare; }

public void setAvailableSpare(String availableSpare) { this.availableSpare = availableSpare; }
    @JsonProperty("serviceType")
    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    @Transient
    @JsonProperty("serviceTypes")
    public List<String> getServiceTypeList() {
        if (serviceType == null || serviceType.isBlank()) return List.of();
        return Arrays.asList(serviceType.split(","));
    }

    // Called by service when multiple service types are provided
    public void setServiceTypeList(List<String> types) {
        this.serviceType = (types == null || types.isEmpty())
            ? null
            : String.join(",", types);
    }
    public Object getValue() {
        if (valueNum != null) return valueNum;
        if (looksLikeUrlArray(valueStr)) return null;
        return valueStr;
    }

    public void setValue(Object value) {
        if (value == null) { valueStr = null; valueNum = null; return; }
        if (value instanceof Number) {
            valueNum = ((Number) value).doubleValue();
            valueStr = null;
        } else {
            valueStr = value.toString();
            valueNum = null;
        }
    }

    private static boolean looksLikeUrlArray(String raw) {
        if (raw == null) return false;
        String trimmed = raw.trim();
        if (!(trimmed.startsWith("[") && trimmed.endsWith("]"))) {
            return false;
        }
        String inner = trimmed.substring(1, trimmed.length() - 1).trim();
        if (inner.isEmpty()) return false;
        String first = inner;
        int commaIndex = inner.indexOf(',');
        if (commaIndex >= 0) {
            first = inner.substring(0, commaIndex).trim();
        }
        if (first.startsWith("\"") && first.endsWith("\"") && first.length() >= 2) {
            first = first.substring(1, first.length() - 1);
        }
        String lower = first.toLowerCase();
        return lower.startsWith("http://") || lower.startsWith("https://");
    }


@Transient
@JsonIgnore  
public List<Map<String, Object>> getSpareDetails() {
    if (availableSpare == null || availableSpare.isBlank()) return List.of();
    List<Map<String, Object>> result = new ArrayList<>();
    for (String entry : availableSpare.split(",")) {
        String[] parts = entry.trim().split(":");
        Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("partId", parts[0]);
        map.put("quantity", parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
        result.add(map);
    }
    return result;
}
public void setSpareDetails(List<Map<String, Object>> spares) {
    if (spares == null || spares.isEmpty()) {
        this.availableSpare = null;
        return;
    }
    this.availableSpare = spares.stream()
        .map(s -> s.get("partId") + ":" + s.getOrDefault("quantity", 1))
        .collect(java.util.stream.Collectors.joining(","));
}


public void setAvailableSpareList(List<String> spares) {
    this.availableSpare = (spares == null || spares.isEmpty())
        ? null
        : spares.stream().map(id -> id + ":1").collect(java.util.stream.Collectors.joining(","));
}
public String getFormId() {
	return formId;
}
public void setFormId(String formId) {
	this.formId = formId;
}

}
