package com.inspoworks.ats.api.model;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.dto.FormDto;
import com.inspoworks.ats.api.masters.model.IncidentImage;
import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.model.InspectionSchedule;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;

@Entity
@Table(name = "tbl_incidents")
public class Incident extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = Constants.INCIDENTID)
	private String incidentId;
	
	@Column(name = Constants.ASSETID)
	private String assetId;
	
	 /**
     * BREAKDOWN  – manual, non-scheduled incident raised by manager
     * PREVENTIVE – scheduled, auto-generated incident
     */
    @Column(name = "incident_type")
    private String incidentType;
    
	@Column(name = Constants.ASSIGNTO)
	private String assignTo;
	
	@Column(name = "priority")
	private String priority;
	
	@Column(name = Constants.ISSUE)
	private String issue;

	@Column(name = Constants.NOTES)
	private String note;
	
	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "incident_id")  
	private List<IncidentImage> images = new ArrayList<>();

	@Column(name = Constants.STATUS)
	private String status;


	@Column(name = "start_date")
	private String startDate;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "incident_forms", joinColumns = @JoinColumn(name = "incident_id"))
	@Column(name = "form_id")
	private List<String> formIds = new ArrayList<>();
	
	
	
	@Column(name = "cron_expression")	
	private String cronExpression;


	@Transient
	private String assetName;
	@Transient
	private String assignedName;
	@Transient
	private List<FileResponse> files;
	@Transient
	private InspectionSchedule scheduleDetails;
	@Transient
	private String source;
	@Transient
	private List<String> parts;
	
	@Transient
	private List<FormDto> formData;
	
	@Transient
	private String inspectionStatus;
	
	@Transient
	private Inspection inspectionData;
	
	@Transient
	private Double incidentCost;

	public Double getIncidentCost() { return incidentCost; }
	public void setIncidentCost(Double incidentCost) { this.incidentCost = incidentCost; }
	public String getIncidentId() {
		return incidentId;
	}
	public void setIncidentId(String incidentId) {
		this.incidentId = incidentId;
	}
	public String getAssetId() {
		return assetId;
	}
	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}
	public String getIncidentType() {
		return incidentType;
	}
	public void setIncidentType(String incidentType) {
		this.incidentType = incidentType;
	}
	public String getAssignTo() {
		return assignTo;
	}
	public void setAssignTo(String assignTo) {
		this.assignTo = assignTo;
	}
	public String getPriority() {
		return priority;
	}
	public void setPriority(String priority) {
		this.priority = priority;
	}
	public String getIssue() {
		return issue;
	}
	public void setIssue(String issue) {
		this.issue = issue;
	}
	public String getNote() {
		return note;
	}
	public void setNote(String note) {
		this.note = note;
	}
	public List<IncidentImage> getImages() {
		return images;
	}
	public void setImages(List<IncidentImage> images) {
		this.images = images;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public String getAssetName() {
		return assetName;
	}
	public void setAssetName(String assetName) {
		this.assetName = assetName;
	}
	public String getStartDate() {
		return startDate;
	}
	public void setStartDate(String startDate) {
		this.startDate = startDate;
	}
	public List<FileResponse> getFiles() {
		return files;
	}
	public void setFiles(List<FileResponse> files) {
		this.files = files;
	}
	public InspectionSchedule getScheduleDetails() {
		return scheduleDetails;
	}
	public void setScheduleDetails(InspectionSchedule scheduleDetails) {
		this.scheduleDetails = scheduleDetails;
	}
	public List<String> getFormIds() {
		return formIds;
	}
	public void setFormIds(List<String> formIds) {
		this.formIds = formIds;
	}
	public String getAssignedName() {
		return assignedName;
	}
	public void setAssignedName(String assignedName) {
		this.assignedName = assignedName;
	}
	public String getSource() {
		return source;
	}
	public void setSource(String source) {
		this.source = source;
	}
	public List<String> getParts() {
		return parts;
	}
	public void setParts(List<String> parts) {
		this.parts = parts;
	}
	public List<FormDto> getFormData() {
		return formData;
	}
	public void setFormData(List<FormDto> formData) {
		this.formData = formData;
	}
	public String getInspectionStatus() {
		return inspectionStatus;
	}
	public void setInspectionStatus(String inspectionStatus) {
		this.inspectionStatus = inspectionStatus;
	}
	public Inspection getInspectionData() {
		return inspectionData;
	}
	public void setInspectionData(Inspection inspectionData) {
		this.inspectionData = inspectionData;
	}
	public String getCronExpression() {
		return cronExpression;
	}
	public void setCronExpression(String cronExpression) {
		this.cronExpression = cronExpression;
	}
	

	
	
}
