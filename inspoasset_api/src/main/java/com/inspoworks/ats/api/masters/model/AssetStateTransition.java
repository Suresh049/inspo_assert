package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_asset_state_transition")
public class AssetStateTransition extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "transitionId")
	private String transitionId;

	@Column(name = "fromStateId")
	private String fromStateId; // nullable (null = any state)

	@Column(name = "toStateId", nullable = false)
	private String toStateId;

	@Column(name = "orgId", nullable = false)
	private String orgId;

	@Column(name = "requiresApproval")
	private Boolean requiresApproval; // default false

	@Column(name = "approvalWorkflowId")
	private String approvalWorkflowId;

	@Column(name = "isActive")
	private Boolean isActive; // default true

	@Column(name = "priority")
	private Integer priority; // transition priority

	@Column(name = "conditions", length = 2000)
	private String conditions; // JSON conditional rules

	@Column(name = "notes", length = 1000)
	private String notes;

	public String getTransitionId() {
		return transitionId;
	}

	public void setTransitionId(String transitionId) {
		this.transitionId = transitionId;
	}

	public String getFromStateId() {
		return fromStateId;
	}

	public void setFromStateId(String fromStateId) {
		this.fromStateId = fromStateId;
	}

	public String getToStateId() {
		return toStateId;
	}

	public void setToStateId(String toStateId) {
		this.toStateId = toStateId;
	}

	public String getOrgId() {
		return orgId;
	}

	public void setOrgId(String orgId) {
		this.orgId = orgId;
	}

	public Boolean getRequiresApproval() {
		return requiresApproval;
	}

	public void setRequiresApproval(Boolean requiresApproval) {
		this.requiresApproval = requiresApproval;
	}

	public String getApprovalWorkflowId() {
		return approvalWorkflowId;
	}

	public void setApprovalWorkflowId(String approvalWorkflowId) {
		this.approvalWorkflowId = approvalWorkflowId;
	}

	public Boolean getIsActive() {
		return isActive;
	}

	public void setIsActive(Boolean isActive) {
		this.isActive = isActive;
	}

	public Integer getPriority() {
		return priority;
	}

	public void setPriority(Integer priority) {
		this.priority = priority;
	}

	public String getConditions() {
		return conditions;
	}

	public void setConditions(String conditions) {
		this.conditions = conditions;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

}
