package com.inspoworks.ats.api.masters.model;

import java.util.Date;
import java.util.List;

import org.springframework.data.annotation.Transient;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

@Entity
@Table(name = "tbl_inspection_schedule")
public class InspectionSchedule extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "schedule_id")
	private String scheduleId;

	@Column(name = "form_id")
	private String formId;

//	@Column(name = "frequency", nullable = false, length = 20)
//	private String frequency;

	@Column(name = "last_run")
	@Temporal(TemporalType.TIMESTAMP)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
	private Date lastRun;

	@Column(name = "next_due")
	@Temporal(TemporalType.TIMESTAMP)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
	private Date nextDue;

	@Column(name = "active")
	private Boolean active = true;
	
	@Column(name = "inspector_id")
	private String inspectorId;
	
	@Column(name = "incident_id")
	private String incidentId;
	
	@ElementCollection
	@CollectionTable(
	    name = "inspection_schedule_assets",
	    joinColumns = @JoinColumn(name = "schedule_id")
	)
	@Column(name = "asset_id")
	private List<String> assetIds;
	@Column(name = "cron_expression")
	private String cronExpression;
	@Transient
	private String inspectorName;
	
	@Column(name = "start_date")
	@Temporal(TemporalType.TIMESTAMP)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
	private Date startDate;

	@Transient
	private String formName;

	@Transient
	private List<String> assetNames;

	public List<String> getAssetNames() { return assetNames; }
	public void setAssetNames(List<String> assetNames) { this.assetNames = assetNames; }
	public String getFormName() { return formName; }
	public void setFormName(String formName) { this.formName = formName; }
	public String getInspectorName() { return inspectorName; }
	public void setInspectorName(String inspectorName) { this.inspectorName = inspectorName; }

	public String getScheduleId() {
		return scheduleId;
	}

	public void setScheduleId(String scheduleId) {
		this.scheduleId = scheduleId;
	}

	public String getFormId() {
		return formId;
	}

	public void setFormId(String formId) {
		this.formId = formId;
	}



//	public String getFrequency() {
//		return frequency;
//	}
//
//	public void setFrequency(String frequency) {
//		this.frequency = frequency;
//	}

	public Date getLastRun() {
		return lastRun;
	}

	public void setLastRun(Date lastRun) {
		this.lastRun = lastRun;
	}

	public Date getNextDue() {
		return nextDue;
	}

	public void setNextDue(Date nextDue) {
		this.nextDue = nextDue;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
	}

	public String getInspectorId() {
		return inspectorId;
	}

	public void setInspectorId(String inspectorId) {
		this.inspectorId = inspectorId;
	}

	public List<String> getAssetIds() {
		return assetIds;
	}

	public void setAssetIds(List<String> assetIds) {
		this.assetIds = assetIds;
	}

	public String getIncidentId() {
		return incidentId;
	}
	public void setIncidentId(String incidentId) {
		this.incidentId = incidentId;
	}
	public Date getStartDate() {
		return startDate;
	}
	public void setStartDate(Date startDate) {
		this.startDate = startDate;
	}
	public String getCronExpression() {
		return cronExpression;
	}
	public void setCronExpression(String cronExpression) {
		this.cronExpression = cronExpression;
	}
	
	
}
