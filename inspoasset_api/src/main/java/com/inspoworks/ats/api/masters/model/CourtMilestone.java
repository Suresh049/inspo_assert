package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_court_milestone")
public class CourtMilestone extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "milestoneId")
	private String milestoneId;

	@Column(name = "caseId")
	private String caseId;

	@Column(name = "milestoneType")
	private String milestoneType; // HEARING, TRIAL, MOTION, SETTLEMENT, APPEAL, JUDGMENT

	@Column(name = "milestoneDate")
	private Date milestoneDate;

	@Column(name = "description")
	private String description;

	@Column(name = "outcome")
	private String outcome; // PENDING, APPROVED, DENIED, DISMISSED

	@Column(name = "notes")
	private String notes;

	@Column(name = "scheduledBy")
	private String scheduledBy;

	public String getMilestoneId() {
		return milestoneId;
	}

	public void setMilestoneId(String milestoneId) {
		this.milestoneId = milestoneId;
	}

	public String getCaseId() {
		return caseId;
	}

	public void setCaseId(String caseId) {
		this.caseId = caseId;
	}

	public String getMilestoneType() {
		return milestoneType;
	}

	public void setMilestoneType(String milestoneType) {
		this.milestoneType = milestoneType;
	}

	public Date getMilestoneDate() {
		return milestoneDate;
	}

	public void setMilestoneDate(Date milestoneDate) {
		this.milestoneDate = milestoneDate;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getOutcome() {
		return outcome;
	}

	public void setOutcome(String outcome) {
		this.outcome = outcome;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public String getScheduledBy() {
		return scheduledBy;
	}

	public void setScheduledBy(String scheduledBy) {
		this.scheduledBy = scheduledBy;
	}

}
