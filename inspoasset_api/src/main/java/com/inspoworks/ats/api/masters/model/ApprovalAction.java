package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

@Entity
@Table(name = "tbl_approval_action")
public class ApprovalAction extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "actionId")
	private String actionId;

	@Column(name = "requestId", nullable = false)
	private String requestId;

	@Column(name = "stepId", nullable = false)
	private String stepId;

	@Column(name = "actionBy", nullable = false)
	private String actionBy; // user ID

	@Column(name = "action", nullable = false)
	private String action; // APPROVE, REJECT, DELEGATE

	@Column(name = "actionDate", nullable = false)
	@Temporal(TemporalType.DATE)
	private Date actionDate;

	@Column(name = "comments", length = 2000)
	private String comments;

	@Column(name = "delegatedTo")
	private String delegatedTo; // user ID if delegated

	public String getActionId() {
		return actionId;
	}

	public void setActionId(String actionId) {
		this.actionId = actionId;
	}

	public String getRequestId() {
		return requestId;
	}

	public void setRequestId(String requestId) {
		this.requestId = requestId;
	}

	public String getStepId() {
		return stepId;
	}

	public void setStepId(String stepId) {
		this.stepId = stepId;
	}

	public String getActionBy() {
		return actionBy;
	}

	public void setActionBy(String actionBy) {
		this.actionBy = actionBy;
	}

	public String getAction() {
		return action;
	}

	public void setAction(String action) {
		this.action = action;
	}

	public Date getActionDate() {
		return actionDate;
	}

	public void setActionDate(Date actionDate) {
		this.actionDate = actionDate;
	}

	public String getComments() {
		return comments;
	}

	public void setComments(String comments) {
		this.comments = comments;
	}

	public String getDelegatedTo() {
		return delegatedTo;
	}

	public void setDelegatedTo(String delegatedTo) {
		this.delegatedTo = delegatedTo;
	}

}
