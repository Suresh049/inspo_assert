package com.inspoworks.ats.api.dto;

public class SpareData {

    private String spareId; 
    private String partName; 
    private String partNumber;
    private String partPrice;
    private String partQuantity;


    public SpareData(String spareId, String partName, String partNumber,
                     String partPrice, String partQuantity) {
        this.spareId = spareId;
        this.partName = partName;
        this.partNumber = partNumber;
        this.partPrice = partPrice;
        this.partQuantity = partQuantity;
    }

    public String getSpareId() { return spareId; }
    public void setSpareId(String spareId) { this.spareId = spareId; }

    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }

    public String getPartNumber() { return partNumber; }
    public void setPartNumber(String partNumber) { this.partNumber = partNumber; }

    public String getPartPrice() { return partPrice; }
    public void setPartPrice(String partPrice) { this.partPrice = partPrice; }

    public String getPartQuantity() { return partQuantity; }
    public void setPartQuantity(String partQuantity) { this.partQuantity = partQuantity; }

}
