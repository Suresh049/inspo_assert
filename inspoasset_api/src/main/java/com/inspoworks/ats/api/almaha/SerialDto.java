package com.inspoworks.ats.api.almaha;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SerialDto {

    @JsonProperty("ItemCode")
    private String itemCode;

    @JsonProperty("ItemName")
    private String itemName;

    @JsonProperty("IntrSerial")
    private String intrSerial;

    @JsonProperty("Quantity")
    private String quantity;

    @JsonProperty("BaseType")
    private Integer baseType;

    @JsonProperty("BaseEntry")
    private Integer baseEntry;

    public String getItemCode() { return itemCode; }
    public String getItemName() { return itemName; }
    public String getIntrSerial() { return intrSerial; }
    public String getQuantity() { return quantity; }
    public Integer getBaseType() { return baseType; }
    public Integer getBaseEntry() { return baseEntry; }

    @Override
    public String toString() {
        return "SerialDto{itemCode='" + itemCode + "', itemName='" + itemName
                + "', intrSerial='" + intrSerial + "', quantity='" + quantity + "'}";
    }
}
