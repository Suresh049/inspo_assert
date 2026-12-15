package com.inspoworks.ats.api.dto;

public class AssetDataDto {

     private String assetId;
    private String assetName;

    public AssetDataDto(String assetId, String assetName) {
        this.assetId = assetId;
        this.assetName = assetName;
    }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }
    public String getAssetName() { return assetName; }
    public void setAssetName(String assetName) { this.assetName = assetName; }

}
