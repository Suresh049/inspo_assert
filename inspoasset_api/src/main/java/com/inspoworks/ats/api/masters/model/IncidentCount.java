package com.inspoworks.ats.api.masters.model;

public class IncidentCount {
	
	private Long totalCount;
	private Long newCount;
	private Long inprogres;
	private Long holdCount;
	private Long closedCount;
	private Long cancelledCount;
	public Long getTotalCount() {
		return totalCount;
	}
	public void setTotalCount(Long totalCount) {
		this.totalCount = totalCount;
	}
	public Long getNewCount() {
		return newCount;
	}
	public void setNewCount(Long newCount) {
		this.newCount = newCount;
	}
	public Long getInprogres() {
		return inprogres;
	}
	public void setInprogres(Long inprogres) {
		this.inprogres = inprogres;
	}
	public Long getHoldCount() {
		return holdCount;
	}
	public void setHoldCount(Long holdCount) {
		this.holdCount = holdCount;
	}
	public Long getClosedCount() {
		return closedCount;
	}
	public void setClosedCount(Long closedCount) {
		this.closedCount = closedCount;
	}
	public Long getCancelledCount() {
		return cancelledCount;
	}
	public void setCancelledCount(Long cancelledCount) {
		this.cancelledCount = cancelledCount;
	}
	
	

}
