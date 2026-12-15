package com.inspoworks.ats.api.dto;

public class DashboardFilterData {
	private String siteId;
	private String locationId;
	private String roomId;
	private String categoryId;
	private String assetType;
	private String assetState;
	private boolean onlyAssets = false;
	public boolean isOnlyAssets() {
		return onlyAssets;
	}
	public void setOnlyAssets(boolean onlyAssets) {
		this.onlyAssets = onlyAssets;
	}
	public String getSiteId() {
		return siteId;
	}
	public void setSiteId(String siteId) {
		this.siteId = siteId;
	}
	public String getLocationId() {
		return locationId;
	}
	public void setLocationId(String locationId) {
		this.locationId = locationId;
	}
	public String getRoomId() {
		return roomId;
	}
	public void setRoomId(String roomId) {
		this.roomId = roomId;
	}
	public String getCategoryId() {
		return categoryId;
	}
	public void setCategoryId(String categoryId) {
		this.categoryId = categoryId;
	}
	public String getAssetType() {
		return assetType;
	}
	public void setAssetType(String assetType) {
		this.assetType = assetType;
	}
	public String getAssetState() {
		return assetState;
	}
	public void setAssetState(String assetState) {
		this.assetState = assetState;
	}
	

}
