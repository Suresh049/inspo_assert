package com.inspoworks.ats.api.masters.dto;

import java.util.List;

public class AssetTypeCountResponse {

    private long totalElements;
    private List<AssetTypeCountDTO> content;

    public AssetTypeCountResponse(List<AssetTypeCountDTO> content) {
        this.content = content;
        this.totalElements = content != null ? content.size() : 0;
    }

    public long getTotalElements() { return totalElements; }
    public void setTotalElements(long totalElements) { this.totalElements = totalElements; }

    public List<AssetTypeCountDTO> getContent() { return content; }
    public void setContent(List<AssetTypeCountDTO> content) { this.content = content; }
}