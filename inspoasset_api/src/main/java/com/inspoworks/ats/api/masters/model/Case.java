package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.annotation.Transient;

@Entity
@Table(name = "tbl_case")
public class Case extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "caseId")
	private String caseId;

	@Column(name = "caseNumber")
	private String caseNumber;

	@Column(name = "caseTitle")
	private String caseTitle;

	@Column(name = "caseType")
	private String caseType; // INVESTIGATION, COURT_CASE, LEGAL_MATTER, FORFEITURE

	@Column(name = "status")
	private String status; // OPEN, CLOSED, PENDING, DISMISSED

	@Column(name = "description")
	private String description;

	@Column(name = "openedDate")
	private Date openedDate;

	@Column(name = "closedDate")
	private Date closedDate;

	@Column(name = "courtName")
	private String courtName;

	@Column(name = "courtCaseNumber")
	private String courtCaseNumber;

	@Column(name = "investigatingAgency")
	private String investigatingAgency;

	@Column(name = "assignedTo")
	private String assignedTo;

	@Column(name = "notes")
	private String notes;

	 @Transient 
    private String assignedToName;

	
	public String getCaseId() {
		return caseId;
	}

	public void setCaseId(String caseId) {
		this.caseId = caseId;
	}

	public String getCaseNumber() {
		return caseNumber;
	}

	public void setCaseNumber(String caseNumber) {
		this.caseNumber = caseNumber;
	}

	public String getCaseTitle() {
		return caseTitle;
	}

	public void setCaseTitle(String caseTitle) {
		this.caseTitle = caseTitle;
	}

	public String getCaseType() {
		return caseType;
	}

	public void setCaseType(String caseType) {
		this.caseType = caseType;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Date getOpenedDate() {
		return openedDate;
	}

	public void setOpenedDate(Date openedDate) {
		this.openedDate = openedDate;
	}

	public Date getClosedDate() {
		return closedDate;
	}

	public void setClosedDate(Date closedDate) {
		this.closedDate = closedDate;
	}

	public String getCourtName() {
		return courtName;
	}

	public void setCourtName(String courtName) {
		this.courtName = courtName;
	}

	public String getCourtCaseNumber() {
		return courtCaseNumber;
	}

	public void setCourtCaseNumber(String courtCaseNumber) {
		this.courtCaseNumber = courtCaseNumber;
	}

	public String getInvestigatingAgency() {
		return investigatingAgency;
	}

	public void setInvestigatingAgency(String investigatingAgency) {
		this.investigatingAgency = investigatingAgency;
	}

	public String getAssignedTo() {
		return assignedTo;
	}

	public void setAssignedTo(String assignedTo) {
		this.assignedTo = assignedTo;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

    public String getAssignedToName() {
        return assignedToName;
    }

    public void setAssignedToName(String assignedToName) {
        this.assignedToName = assignedToName;
    }

}
