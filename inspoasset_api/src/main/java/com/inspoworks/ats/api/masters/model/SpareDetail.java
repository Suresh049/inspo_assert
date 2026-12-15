package com.inspoworks.ats.api.masters.model;

public class SpareDetail {

    private String partId;
    private int quantity;
    private String partName;
    public SpareDetail() {}

    public SpareDetail(String partId, int quantity) {
        this.partId = partId;
        this.quantity = quantity;
    }

    public String getPartId() { return partId; }
    public void setPartId(String partId) { this.partId = partId; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }
}
