package com.inspoworks.ats.api.dto;

public class AssetSummaryState {
	
	private int workingStatus;
	private int expired;
	private int inStore;
	private int repaired;
	public int getWorkingStatus() {
		return workingStatus;
	}
	public void setWorkingStatus(int workingStatus) {
		this.workingStatus = workingStatus;
	}
	public int getExpired() {
		return expired;
	}
	public void setExpired(int expired) {
		this.expired = expired;
	}
	public int getInStore() {
		return inStore;
	}
	public void setInStore(int inStore) {
		this.inStore = inStore;
	}
	public int getRepaired() {
		return repaired;
	}
	public void setRepaired(int repaired) {
		this.repaired = repaired;
	} 
	
	
}
