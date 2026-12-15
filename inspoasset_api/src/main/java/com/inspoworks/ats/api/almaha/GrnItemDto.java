package com.inspoworks.ats.api.almaha;

import com.fasterxml.jackson.annotation.JsonProperty;

public class GrnItemDto {

    @JsonProperty("ItemCode")
    private String itemCode;

    @JsonProperty("Dscription")
    private String description;

    @JsonProperty("Quantity")
    private Double quantity;

    @JsonProperty("UOM")
    private String uom;

    @JsonProperty("ItemGroupCode")
    private Integer itemGroupCode;

    @JsonProperty("ManBtchNum")
    private String manBtchNum;

    @JsonProperty("ManSerNum")
    private String manSerNum;

    public String getItemCode() { return itemCode; }
    public String getDescription() { return description; }
    public Double getQuantity() { return quantity; }
    public String getUom() { return uom; }
    public Integer getItemGroupCode() { return itemGroupCode; }
    public String getManBtchNum() { return manBtchNum; }
    public String getManSerNum() { return manSerNum; }

    public boolean isBatchManaged() { return "Y".equals(manBtchNum); }
    public boolean isSerialManaged() { return "Y".equals(manSerNum); }

    @Override
    public String toString() {
        return "GrnItemDto{itemCode='" + itemCode + "', description='" + description
                + "', quantity=" + quantity + ", uom='" + uom + "'}";
    }
}
