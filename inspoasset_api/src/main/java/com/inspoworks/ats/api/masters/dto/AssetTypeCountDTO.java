package com.inspoworks.ats.api.masters.dto;


public class AssetTypeCountDTO {

    private String id;
    private String assetType;
    private Long assetcount;

    public AssetTypeCountDTO(String id, String assetType, Long assetcount) {
        this.id = id;
        this.assetType = assetType;
        this.assetcount = assetcount;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAssetType() { return assetType; }
    public void setAssetType(String assetType) { this.assetType = assetType; }

    public Long getAssetcount() { return assetcount; }
    public void setAssetcount(Long assetcount) { this.assetcount = assetcount; }
}
