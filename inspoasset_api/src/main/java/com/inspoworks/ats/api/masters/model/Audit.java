package com.inspoworks.ats.api.masters.model;

import java.util.List;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity

@Table(name  ="tbl_audit")
public class Audit extends BaseModel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "atId")
	private String atId;
	
	@Column(name = "auditId")
	private String auditId;
	
	@Column(name = "ast_Id")
	private String assetId;
	
	@Column(name = "status")
	private String status;
	
	@Column(name = "question")
	@ElementCollection
	private List<String> question; 
	
	@Column(name = "attachments")
	private String attachments;
	
	@Column(name = "notes")
	private String notes;

	public String getAtId() {
		return atId;
	}

	public void setAtId(String atId) {
		this.atId = atId;
	}

	public String getAuditId() {
		return auditId;
	}

	public void setAuditId(String auditId) {
		this.auditId = auditId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public List<String> getQuestion() {
		return question;
	}

	public void setQuestion(List<String> question) {
		this.question = question;
	}

	public String getAttachments() {
		return attachments;
	}

	public void setAttachments(String attachments) {
		this.attachments = attachments;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public Audit(String atId, String auditId, String assetId, String status, List<String> question, String attachments,
			String notes) {
		super();
		this.atId = atId;
		this.auditId = auditId;
		this.assetId = assetId;
		this.status = status;
		this.question = question;
		this.attachments = attachments;
		this.notes = notes;
	}
	
	public Audit() {
		super();
		
	}
	
	
	
	
	
	
	
	
	
}
