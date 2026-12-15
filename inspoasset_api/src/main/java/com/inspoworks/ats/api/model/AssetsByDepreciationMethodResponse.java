package com.inspoworks.ats.api.model;

import java.util.List;

public class AssetsByDepreciationMethodResponse {
    private Long totalAssets;
    private List<DepreciationMethodStat> data;

    public AssetsByDepreciationMethodResponse() {}

    public AssetsByDepreciationMethodResponse(Long totalAssets, List<DepreciationMethodStat> data) {
        this.totalAssets = totalAssets;
        this.data = data;
    }

    public Long getTotalAssets() { return totalAssets; }
    public void setTotalAssets(Long totalAssets) { this.totalAssets = totalAssets; }
    public List<DepreciationMethodStat> getData() { return data; }
    public void setData(List<DepreciationMethodStat> data) { this.data = data; }
}
