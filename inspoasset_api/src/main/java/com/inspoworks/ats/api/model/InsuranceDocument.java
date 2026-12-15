package com.inspoworks.ats.api.model;

import java.util.Date;
import jakarta.persistence.*;
import org.springframework.data.domain.Persistable;
import com.inspoworks.ats.api.base.model.BaseModel;

@Entity
@Table(name = "tbl_insurance_document")
public class InsuranceDocument extends BaseModel implements Persistable<String> {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "doc_id")
    private String docId;

    @Column(name = "insurance_id", nullable = false)
    private String insuranceId;

    @Column(name = "file_id", nullable = false, unique = true)
    private String fileId;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "file_type")
    private String fileType;

    @Column(name = "file_url")
    private String fileUrl;

    @Column(name = "file_path")
    private String filePath;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "uploaded_date")
    private Date uploadedDate;

    @Column(name = "description")
    private String description;

    @Transient
    private boolean isNew = true;

    @Override
    public String getId() {
        return docId;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PrePersist
    @PostLoad
    void markState() {
        this.isNew = (this.docId == null);
    }

    public String getDocId() { return docId; }
    public void setDocId(String docId) { this.docId = docId; }

    public String getInsuranceId() { return insuranceId; }
    public void setInsuranceId(String insuranceId) { this.insuranceId = insuranceId; }

    public String getFileId() { return fileId; }
    public void setFileId(String fileId) { this.fileId = fileId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }

    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }

    public Date getUploadedDate() { return uploadedDate; }
    public void setUploadedDate(Date uploadedDate) { this.uploadedDate = uploadedDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}