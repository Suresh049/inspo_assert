package com.inspoworks.ats.api.quantity.model;

public class CustomerSummary {

	private Integer totalCount;
	private Integer activeCount;
	private Integer inactiveCount;
	private Integer blockedCount;
	public Integer getTotalCount() {
		return totalCount;
	}
	public void setTotalCount(Integer totalCount) {
		this.totalCount = totalCount;
	}
	public Integer getActiveCount() {
		return activeCount;
	}
	public void setActiveCount(Integer activeCount) {
		this.activeCount = activeCount;
	}
	public Integer getInactiveCount() {
		return inactiveCount;
	}
	public void setInactiveCount(Integer inactiveCount) {
		this.inactiveCount = inactiveCount;
	}
	public Integer getBlockedCount() {
		return blockedCount;
	}
	public void setBlockedCount(Integer blockedCount) {
		this.blockedCount = blockedCount;
	}
	
	
	
}
