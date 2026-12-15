package com.inspoworks.ats.api.masters.model;

import java.util.ArrayList;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.dto.FormDto;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;

import com.inspoworks.ats.api.masters.dto.CheckListForms;
import com.inspoworks.ats.api.masters.dto.CheckListForms;
import com.inspoworks.ats.api.masters.model.InspectionFormItem;
import com.inspoworks.ats.api.masters.model.InspectionResponse;

import java.util.List;

@Entity
@Table(name = "tbl_inspection")
public class Inspection extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "inspection_id")
	private String inspectionId;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "inspection_forms", joinColumns = @JoinColumn(name = "inspection_id"))
	@Column(name = "form_id")
	private List<String> formIds = new ArrayList<>();

	@Column(name = "form_version")
	private Integer formVersion;

	@Column(name = "inspector_id")
	private String inspectorId;
	
	@Column(name = "scheduled_id")
	private String scheduledId;

	@Column(name = "scheduled_date", nullable = false)
	@Temporal(TemporalType.TIMESTAMP)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private Date scheduledDate;

	@Column(name = "completed_date")
	@Temporal(TemporalType.TIMESTAMP)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
	private Date completedDate;

	@Column(name = "status", length = 20)
	private String status = "SCHEDULED";

	@Column(name = "asset_id")
	private String assetId;

	@Column(name = "site_id")
	private String siteId;

	@Column(name = "location_id")
	private String locationId;

	@Column(name = "audit_id")
	private String auditId;
	
	@Column(name = "scheduled")
	private Boolean scheduled;
	
	@Column(name = "incident_id")
	private String incidentId;

	@Transient
	private InspectionForm form;

	@Transient
	private String formName;

	@Transient
	private String inspectorName;

	@Transient
	private String assetName;

	@Transient
	private String siteName;

	@Transient
	private List<CheckListForms> checkListItems;

	@Transient
	private List<InspectionResponse> responses;

	// @Transient
	// private String spareId;
	// @Transient
	// private List<String> spareId;
	// @Transient
	// private String serviceTypeId;
	// @Transient
    // private List<String> availableSpare;

	@Transient
	private String spareName;

	@Transient
	private String serviceTypeName;

		@Transient
	private Date overdueDate;
	@Column(name = "service_type_id")
	private String serviceTypeId;


	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(
		name = "inspection_available_spare",
		joinColumns = @JoinColumn(name = "inspection_id")
	)
	@Column(name = "spare_entry")
	private List<String> availableSpare = new ArrayList<>();


	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(
		name = "inspection_spare_id",
		joinColumns = @JoinColumn(name = "inspection_id")
	)
	@Column(name = "spare_id")
	private List<String> spareId = new ArrayList<>();

@Transient
private List<SpareDetail> spares;

@Transient
private List<ServiceTypeDetail> serviceTypes;

@Transient
private Boolean isIncidentPresent = false;

@Transient
private List<FormDto> formData;

@Transient
private String inspectionType;

public Boolean getIsIncidentPresent() { return isIncidentPresent; }
public void setIsIncidentPresent(Boolean isIncidentPresent) { this.isIncidentPresent = isIncidentPresent; }

public List<ServiceTypeDetail> getServiceTypes() { return serviceTypes; }
public void setServiceTypes(List<ServiceTypeDetail> serviceTypes) { this.serviceTypes = serviceTypes; }
public List<SpareDetail> getSpares() { return spares; }
public void setSpares(List<SpareDetail> spares) { this.spares = spares; }

public List<String> getAvailableSpare() { return availableSpare; }
public void setAvailableSpare(List<String> availableSpare) { this.availableSpare = availableSpare; }
	public InspectionForm getForm() { return form; }
	public void setForm(InspectionForm form) {
		this.form = form;
		if (form != null) this.formName = form.getName();
	}
	
	public Date getOverdueDate() { return overdueDate; }
	public void setOverdueDate(Date overdueDate) { this.overdueDate = overdueDate; }
	public String getFormName() { return formName; }
	public void setFormName(String formName) { this.formName = formName; }
	public String getInspectorName() { return inspectorName; }
	public void setInspectorName(String inspectorName) { this.inspectorName = inspectorName; }
	public String getAssetName() { return assetName; }
	public void setAssetName(String assetName) { this.assetName = assetName; }
	public String getSiteName() { return siteName; }
	public void setSiteName(String siteName) { this.siteName = siteName; }

	public List<InspectionResponse> getResponses() { return responses; }
	public void setResponses(List<InspectionResponse> responses) { this.responses = responses; }
	// public String getSpareId() { return spareId; }
	// public void setSpareId(String spareId) { this.spareId = spareId; }
	public String getServiceTypeId() { return serviceTypeId; }
	public void setServiceTypeId(String serviceTypeId) { this.serviceTypeId = serviceTypeId; }
	public String getSpareName() { return spareName; }
	public void setSpareName(String spareName) { this.spareName = spareName; }
	public String getServiceTypeName() { return serviceTypeName; }
	public void setServiceTypeName(String serviceTypeName) { this.serviceTypeName = serviceTypeName; }

	public String getInspectionId() {
		return inspectionId;
	}

	public void setInspectionId(String inspectionId) {
		this.inspectionId = inspectionId;
	}



	public List<String> getFormIds() {
		return formIds;
	}
	public void setFormIds(List<String> formIds) {
		this.formIds = formIds;
	}
	public Integer getFormVersion() {
		return formVersion;
	}

	public void setFormVersion(Integer formVersion) {
		this.formVersion = formVersion;
	}

	public String getInspectorId() {
		return inspectorId;
	}

	public void setInspectorId(String inspectorId) {
		this.inspectorId = inspectorId;
	}

	public Date getScheduledDate() {
		return scheduledDate;
	}

	public void setScheduledDate(Date scheduledDate) {
		this.scheduledDate = scheduledDate;
	}

	public Date getCompletedDate() {
		return completedDate;
	}

	public void setCompletedDate(Date completedDate) {
		this.completedDate = completedDate;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public String getSiteId() {
		return siteId;
	}

	public void setSiteId(String siteId) {
		this.siteId = siteId;
	}

	public String getLocationId() {
		return locationId;
	}

	public void setLocationId(String locationId) {
		this.locationId = locationId;
	}

	public String getAuditId() {
		return auditId;
	}

	public void setAuditId(String auditId) {
		this.auditId = auditId;
	}
	public Boolean getScheduled() {
		return scheduled;
	}
	public void setScheduled(Boolean scheduled) {
		this.scheduled = scheduled;
	}

    public List<String> getSpareId() {
        return spareId;
    }

    public void setSpareId(List<String> spareId) {
        this.spareId = spareId;
    }
	public String getScheduledId() {
		return scheduledId;
	}
	public void setScheduledId(String scheduledId) {
		this.scheduledId = scheduledId;
	}
	public String getIncidentId() {
		return incidentId;
	}
	public void setIncidentId(String incidentId) {
		this.incidentId = incidentId;
	}
	public List<FormDto> getFormData() {
		return formData;
	}
	public void setFormData(List<FormDto> formData) {
		this.formData = formData;
	}
	public List<CheckListForms> getCheckListItems() {
		return checkListItems;
	}
	public void setCheckListItems(List<CheckListForms> checkListItems) {
		this.checkListItems = checkListItems;
	}
	public String getInspectionType() {
		return inspectionType;
	}
	public void setInspectionType(String inspectionType) {
		this.inspectionType = inspectionType;
	}
	
}
