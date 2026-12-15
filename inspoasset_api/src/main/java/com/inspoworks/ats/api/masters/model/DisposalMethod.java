package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_disposal_method")
public class DisposalMethod extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "disposalMethodId")
	private String disposalMethodId;

	@Column(name = "methodCode")
	private String methodCode;

	@Column(name = "methodName")
	private String methodName;

	@Column(name = "description", length = 1000)
	private String description;

	@Column(name = "isActive")
	private Boolean isActive;

	@Column(name = "requiresApproval")
	private Boolean requiresApproval;

	@Column(name = "requiresCertification")
	private Boolean requiresCertification;

	@Column(name = "allowedLegalStatuses", length = 2000)
	private String allowedLegalStatuses; // JSON array as string: ["FORFEITED", "DISPOSAL_PENDING"]

	@Column(name = "status")
	private String status;

	public DisposalMethod() {
		super();
	}

	public DisposalMethod(String disposalMethodId, String methodCode, String methodName, String description,
			Boolean isActive, Boolean requiresApproval, Boolean requiresCertification, String allowedLegalStatuses,
			String status) {
		super();
		this.disposalMethodId = disposalMethodId;
		this.methodCode = methodCode;
		this.methodName = methodName;
		this.description = description;
		this.isActive = isActive;
		this.requiresApproval = requiresApproval;
		this.requiresCertification = requiresCertification;
		this.allowedLegalStatuses = allowedLegalStatuses;
		this.status = status;
	}

	public String getDisposalMethodId() {
		return disposalMethodId;
	}

	public void setDisposalMethodId(String disposalMethodId) {
		this.disposalMethodId = disposalMethodId;
	}

	public String getMethodCode() {
		return methodCode;
	}

	public void setMethodCode(String methodCode) {
		this.methodCode = methodCode;
	}

	public String getMethodName() {
		return methodName;
	}

	public void setMethodName(String methodName) {
		this.methodName = methodName;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Boolean getIsActive() {
		return isActive;
	}

	public void setIsActive(Boolean isActive) {
		this.isActive = isActive;
	}

	public Boolean getRequiresApproval() {
		return requiresApproval;
	}

	public void setRequiresApproval(Boolean requiresApproval) {
		this.requiresApproval = requiresApproval;
	}

	public Boolean getRequiresCertification() {
		return requiresCertification;
	}

	public void setRequiresCertification(Boolean requiresCertification) {
		this.requiresCertification = requiresCertification;
	}

	public String getAllowedLegalStatuses() {
		return allowedLegalStatuses;
	}

	public void setAllowedLegalStatuses(String allowedLegalStatuses) {
		this.allowedLegalStatuses = allowedLegalStatuses;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

}
