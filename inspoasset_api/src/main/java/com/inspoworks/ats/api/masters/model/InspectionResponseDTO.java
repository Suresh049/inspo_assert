package com.inspoworks.ats.api.masters.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class InspectionResponseDTO {

    private String inspectionId;
    private String formId;
    private String formItemId;
    private String itemType;
    private String optionSelected;
    private String value;
    private Boolean passFail;
    private String mediaUrl;
    private List<String> url;
    private List<String> fileId;
    private String photoUrl;
    private String videoUrl;
    private String audioUrl;
    private String reason;
    private String availableSpare;
    private String serviceType;
    @JsonAlias({"spareIds"})
    @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
    private List<String> spareId;
    // private String serviceTypeId;
    private List<Map<String, Object>> spares;
    private List<String> serviceTypeId;

    public List<Map<String, Object>> getSpares() { return spares; }
    public void setSpares(List<Map<String, Object>> spares) { this.spares = spares; }

    public List<String> getServiceTypeId() { return serviceTypeId; }
    public void setServiceTypeId(List<String> serviceTypeId) { this.serviceTypeId = serviceTypeId; }
    public String getInspectionId() { return inspectionId; }
    public void setInspectionId(String inspectionId) { this.inspectionId = inspectionId; }

    public String getFormId() { return formId; }
    public void setFormId(String formId) { this.formId = formId; }

    public String getFormItemId() { return formItemId; }
    public void setFormItemId(String formItemId) { this.formItemId = formItemId; }

    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }

    public String getOptionSelected() { return optionSelected; }
    public void setOptionSelected(String optionSelected) { this.optionSelected = optionSelected; }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }

    public Boolean getPassFail() { return passFail; }
    public void setPassFail(Boolean passFail) { this.passFail = passFail; }

    public String getMediaUrl() { return mediaUrl; }
    public void setMediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; }

    public List<String> getUrl() { return url; }
    public void setUrl(List<String> url) { this.url = url; }

    public List<String> getFileId() { return fileId; }
    public void setFileId(List<String> fileId) { this.fileId = fileId; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }

    public String getAudioUrl() { return audioUrl; }
    public void setAudioUrl(String audioUrl) { this.audioUrl = audioUrl; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getAvailableSpare() { return availableSpare; }
    public void setAvailableSpare(String availableSpare) { this.availableSpare = availableSpare; }

    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public List<String> getSpareId() { return spareId; }
    public void setSpareId(List<String> spareId) { this.spareId = spareId; }

    // public String getServiceTypeId() { return serviceTypeId; }
    // public void setServiceTypeId(String serviceTypeId) { this.serviceTypeId = serviceTypeId; }
}