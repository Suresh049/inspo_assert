package com.inspoworks.ats.api.masters.model;

import java.math.BigDecimal;
import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_judgment")
public class Judgment extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "judgmentId")
	private String judgmentId;

	@Column(name = "caseId")
	private String caseId;

	@Column(name = "judgmentType")
	private String judgmentType; // FORFEITURE, RETURN, DISMISSAL, SETTLEMENT

	@Column(name = "judgmentDate")
	private Date judgmentDate;

	@Column(name = "judgmentAmount")
	private BigDecimal judgmentAmount;

	@Column(name = "description")
	private String description;

	@Column(name = "notes")
	private String notes;

	@Column(name = "isFinal")
	private Boolean isFinal;

	public String getJudgmentId() {
		return judgmentId;
	}

	public void setJudgmentId(String judgmentId) {
		this.judgmentId = judgmentId;
	}

	public String getCaseId() {
		return caseId;
	}

	public void setCaseId(String caseId) {
		this.caseId = caseId;
	}

	public String getJudgmentType() {
		return judgmentType;
	}

	public void setJudgmentType(String judgmentType) {
		this.judgmentType = judgmentType;
	}

	public Date getJudgmentDate() {
		return judgmentDate;
	}

	public void setJudgmentDate(Date judgmentDate) {
		this.judgmentDate = judgmentDate;
	}

	public BigDecimal getJudgmentAmount() {
		return judgmentAmount;
	}

	public void setJudgmentAmount(BigDecimal judgmentAmount) {
		this.judgmentAmount = judgmentAmount;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public Boolean getIsFinal() {
		return isFinal;
	}

	public void setIsFinal(Boolean isFinal) {
		this.isFinal = isFinal;
	}

}
