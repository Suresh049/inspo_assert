package com.inspoworks.ats.api.quantity.model;

import com.inspoworks.ats.api.quality.InventoryTrackingDetail;
import com.inspoworks.ats.api.quality.service.GrNumberDetailDto;

import java.util.List;

public class GrAndInventoryDetailDto {
    private List<InventoryTrackingDetail> inventoryList;
    private List<GrNumberDetailDto> grList;

    public List<InventoryTrackingDetail> getInventoryList() {
        return inventoryList;
    }

    public List<GrNumberDetailDto> getGrList() {
        return grList;
    }

    public void setInventoryList(List<InventoryTrackingDetail> inventoryList) {
        this.inventoryList = inventoryList;
    }

    public void setGrList(List<GrNumberDetailDto> grList) {
        this.grList = grList;
    }
}
