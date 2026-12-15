package com.inspoworks.ats.api.masters.model;
import java.util.List;

import com.inspoworks.ats.api.model.FileResponse;

public class InspectionResponseItem {

    private String responseId;
    private String inspectionId;
    private String formItemId;
    private List<String> url;
    private List<String> fileId;
    private String value;
  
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

    public List<String> getUrl() { return url; }
    public void setUrl(List<String> url) { this.url = url; }

    public List<String> getFileId() { return fileId; }
    public void setFileId(List<String> fileId) { this.fileId = fileId; }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
}
