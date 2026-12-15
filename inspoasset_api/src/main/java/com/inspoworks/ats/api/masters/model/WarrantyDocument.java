package com.inspoworks.ats.api.masters.model;

import java.util.Date;
import jakarta.persistence.*;
import com.inspoworks.ats.api.base.model.BaseModel;

@Entity
@Table(name = "tbl_warranty_document")
public class WarrantyDocument extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	private String docId;

	private String warrantyId;
	private String fileId;
	private String fileName;
	private String fileType;
	private String fileUrl;
	private String filePath;
	private Long fileSize;
	private Date uploadedDate;

	public String getDocId() { return docId; }
	public void setDocId(String docId) { this.docId = docId; }
	public String getWarrantyId() { return warrantyId; }
	public void setWarrantyId(String warrantyId) { this.warrantyId = warrantyId; }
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
}