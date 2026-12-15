package com.inspoworks.ats.api.almaha;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ItemDto {

    @JsonProperty("ItemCode")
    private String itemCode;

    @JsonProperty("ItemName")
    private String itemName;

    public String getItemCode() { return itemCode; }
    public String getItemName() { return itemName; }

    @Override
    public String toString() {
        return "ItemDto{itemCode='" + itemCode + "', itemName='" + itemName + "'}";
    }
}
