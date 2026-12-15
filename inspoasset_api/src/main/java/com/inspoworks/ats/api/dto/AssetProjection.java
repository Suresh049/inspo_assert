package com.inspoworks.ats.api.dto;

public class AssetProjection {
	
	private String assetId;
	private String assetName;

	public AssetProjection() {
	}

	public AssetProjection(String assetId, String assetName) { 
		this.assetId = assetId;
		this.assetName = assetName;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public String getAssetName() {
		return assetName;
	}

	public void setAssetName(String assetName) {
		this.assetName = assetName;
	}
	 
}
