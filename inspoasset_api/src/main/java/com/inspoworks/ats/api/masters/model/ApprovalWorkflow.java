package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_approval_workflow")
public class ApprovalWorkflow extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "workflowId")
	private String workflowId;

	@Column(name = "workflowName", nullable = false)
	private String workflowName;

	@Column(name = "orgId", nullable = false)
	private String orgId;

	@Column(name = "workflowType")
	private String workflowType;

	@Column(name = "approvalType")
	private String approvalType;

	@Column(name = "isActive")
	private Boolean isActive;

	@Column(name = "description", length = 2000)
	private String description;

	public String getWorkflowId() {
		return workflowId;
	}

	public void setWorkflowId(String workflowId) {
		this.workflowId = workflowId;
	}

	public String getWorkflowName() {
		return workflowName;
	}

	public void setWorkflowName(String workflowName) {
		this.workflowName = workflowName;
	}

	public String getOrgId() {
		return orgId;
	}

	public void setOrgId(String orgId) {
		this.orgId = orgId;
	}

	public String getWorkflowType() {
		return workflowType;
	}

	public void setWorkflowType(String workflowType) {
		this.workflowType = workflowType;
	}

	public String getApprovalType() {
		return approvalType;
	}

	public void setApprovalType(String approvalType) {
		this.approvalType = approvalType;
	}

	public Boolean getIsActive() {
		return isActive;
	}

	public void setIsActive(Boolean isActive) {
		this.isActive = isActive;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

}
