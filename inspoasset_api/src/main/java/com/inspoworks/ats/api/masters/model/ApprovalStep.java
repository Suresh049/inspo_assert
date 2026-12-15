package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_approval_step")
public class ApprovalStep extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "stepId")
	private String stepId;

	@Column(name = "workflowId", nullable = false)
	private String workflowId;

	@Column(name = "stepOrder", nullable = false)
	private Integer stepOrder;

	@Column(name = "approverType", nullable = false)
	private String approverType;

	@Column(name = "approverId")
	private String approverId;

	@Column(name = "isRequired")
	private Boolean isRequired;

	@Column(name = "timeoutDays")
	private Integer timeoutDays;

	@Column(name = "escalationUserId")
	private String escalationUserId;

	public String getStepId() {
		return stepId;
	}

	public void setStepId(String stepId) {
		this.stepId = stepId;
	}

	public String getWorkflowId() {
		return workflowId;
	}

	public void setWorkflowId(String workflowId) {
		this.workflowId = workflowId;
	}

	public Integer getStepOrder() {
		return stepOrder;
	}

	public void setStepOrder(Integer stepOrder) {
		this.stepOrder = stepOrder;
	}

	public String getApproverType() {
		return approverType;
	}

	public void setApproverType(String approverType) {
		this.approverType = approverType;
	}

	public String getApproverId() {
		return approverId;
	}

	public void setApproverId(String approverId) {
		this.approverId = approverId;
	}

	public Boolean getIsRequired() {
		return isRequired;
	}

	public void setIsRequired(Boolean isRequired) {
		this.isRequired = isRequired;
	}

	public Integer getTimeoutDays() {
		return timeoutDays;
	}

	public void setTimeoutDays(Integer timeoutDays) {
		this.timeoutDays = timeoutDays;
	}

	public String getEscalationUserId() {
		return escalationUserId;
	}

	public void setEscalationUserId(String escalationUserId) {
		this.escalationUserId = escalationUserId;
	}

}
