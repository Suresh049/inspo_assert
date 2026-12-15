package com.inspoworks.ats.api.masters.dto;

public class ComplaintCountDto {

	   private long totalCount;
	    private long openCount;
	    private long inProgressCount;
	    private long resolvedCount;
	    private long closedCount;
	    private long rejectedCount;
	    private long customerCount;
		public long getTotalCount() {
			return totalCount;
		}
		public void setTotalCount(long totalCount) {
			this.totalCount = totalCount;
		}
		public long getOpenCount() {
			return openCount;
		}
		public void setOpenCount(long openCount) {
			this.openCount = openCount;
		}
		public long getInProgressCount() {
			return inProgressCount;
		}
		public void setInProgressCount(long inProgressCount) {
			this.inProgressCount = inProgressCount;
		}
		public long getResolvedCount() {
			return resolvedCount;
		}
		public void setResolvedCount(long resolvedCount) {
			this.resolvedCount = resolvedCount;
		}
		public long getClosedCount() {
			return closedCount;
		}
		public void setClosedCount(long closedCount) {
			this.closedCount = closedCount;
		}
		public long getRejectedCount() {
			return rejectedCount;
		}
		public void setRejectedCount(long rejectedCount) {
			this.rejectedCount = rejectedCount;
		}
		public long getCustomerCount() {
			return customerCount;
		}
		public void setCustomerCount(long customerCount) {
			this.customerCount = customerCount;
		}
	    
	    
	}
