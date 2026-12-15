package com.inspoworks.ats.api.masters.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_inspection_images")
public class InspectionImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inspection_id")
    private String inspectionId;

    // Read-only: owned by @JoinColumn on QualityCheckingResponse side
    @Column(name = "quality_checking_response_id", insertable = false, updatable = false)
    private Integer qualityCheckingResponseId;

    @Column(name = "fileId")
    private String fileId;

    @Column(name = "fileUrl")
    private String fileUrl;

    @Column(name = "fileName")
    private String fileName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getInspectionId() { return inspectionId; }
    public void setInspectionId(String inspectionId) { this.inspectionId = inspectionId; }

    public Integer getQualityCheckingResponseId() { return qualityCheckingResponseId; }
    public void setQualityCheckingResponseId(Integer qualityCheckingResponseId) { 
        this.qualityCheckingResponseId = qualityCheckingResponseId; 
    }

    public String getFileId() { return fileId; }
    public void setFileId(String fileId) { this.fileId = fileId; }

    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
}