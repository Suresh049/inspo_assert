package com.inspoworks.ats.api.quantity.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class DeliveryItemDto {

    @JsonProperty("Dscription")
    private String description;
    @JsonProperty("ItemCode")
    private String itemCode;
    @JsonProperty("ItemGroupCode")
    private Integer itemGroupCode;
    @JsonProperty("ManBtchNum")
    private String manBtchNum;
    @JsonProperty("ManSerNum")
    private String manSerNum;
    @JsonProperty("Quantity")
    private Double quantity;
    @JsonProperty("UOM")
    private String uom;
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	public String getItemCode() {
		return itemCode;
	}
	public void setItemCode(String itemCode) {
		this.itemCode = itemCode;
	}
	public Integer getItemGroupCode() {
		return itemGroupCode;
	}
	public void setItemGroupCode(Integer itemGroupCode) {
		this.itemGroupCode = itemGroupCode;
	}
	public String getManBtchNum() {
		return manBtchNum;
	}
	public void setManBtchNum(String manBtchNum) {
		this.manBtchNum = manBtchNum;
	}
	public String getManSerNum() {
		return manSerNum;
	}
	public void setManSerNum(String manSerNum) {
		this.manSerNum = manSerNum;
	}
	public Double getQuantity() {
		return quantity;
	}
	public void setQuantity(Double quantity) {
		this.quantity = quantity;
	}
	public String getUom() {
		return uom;
	}
	public void setUom(String uom) {
		this.uom = uom;
	}

	
}
