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
@Table(name = "tbl_approval_request")
public class ApprovalRequest extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "requestId")
	private String requestId;

	@Column(name = "assetId", nullable = false)
	private String assetId;

	@Column(name = "workflowId", nullable = false)
	private String workflowId;

	@Column(name = "requestedBy", nullable = false)
	private String requestedBy;

	@Column(name = "requestType", nullable = false)
	private String requestType;

	@Column(name = "fromState")
	private String fromState;

	@Column(name = "toState")
	private String toState;

	@Column(name = "requestData", length = 4000)
	private String requestData;

	@Column(name = "status", nullable = false)
	private String status;

	@Column(name = "currentStepOrder")
	private Integer currentStepOrder;

	@Column(name = "requestedDate", nullable = false)
	@Temporal(TemporalType.DATE)
	private Date requestedDate;

	@Column(name = "completedDate")
	@Temporal(TemporalType.DATE)
	private Date completedDate;

	public String getRequestId() {
		return requestId;
	}

	public void setRequestId(String requestId) {
		this.requestId = requestId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public String getWorkflowId() {
		return workflowId;
	}

	public void setWorkflowId(String workflowId) {
		this.workflowId = workflowId;
	}

	public String getRequestedBy() {
		return requestedBy;
	}

	public void setRequestedBy(String requestedBy) {
		this.requestedBy = requestedBy;
	}

	public String getRequestType() {
		return requestType;
	}

	public void setRequestType(String requestType) {
		this.requestType = requestType;
	}

	public String getFromState() {
		return fromState;
	}

	public void setFromState(String fromState) {
		this.fromState = fromState;
	}

	public String getToState() {
		return toState;
	}

	public void setToState(String toState) {
		this.toState = toState;
	}

	public String getRequestData() {
		return requestData;
	}

	public void setRequestData(String requestData) {
		this.requestData = requestData;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Integer getCurrentStepOrder() {
		return currentStepOrder;
	}

	public void setCurrentStepOrder(Integer currentStepOrder) {
		this.currentStepOrder = currentStepOrder;
	}

	public Date getRequestedDate() {
		return requestedDate;
	}

	public void setRequestedDate(Date requestedDate) {
		this.requestedDate = requestedDate;
	}

	public Date getCompletedDate() {
		return completedDate;
	}

	public void setCompletedDate(Date completedDate) {
		this.completedDate = completedDate;
	}

}
