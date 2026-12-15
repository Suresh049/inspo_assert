package com.inspoworks.ats.api.almaha;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public class StockTransferLine {
	@JsonProperty("ItemCode")
	private String itemCode;
	@JsonProperty("Quantity")
	private Double quantity;
	@JsonProperty("FromWarehouseCode")
	private String fromWarehouseCode;
	@JsonProperty("WarehouseCode")
	private String warehouseCode;

	@JsonProperty("BatchNumbers")
	private List<BatchNumber> batchNumbers;
	@JsonProperty("SerialNumbers")
	private List<SerialNumber> serialNumbers;
	
    @JsonProperty("U_QCNum")
    private String uQcNum;
	@JsonProperty("U_GRNEntry")
	private String uGrnEntry;
	@JsonProperty("U_GRNNum")
	private String uGrnNum;

	public String getItemCode() {
		return itemCode;
	}

	public void setItemCode(String itemCode) {
		this.itemCode = itemCode;
	}

	public Double getQuantity() {
		return quantity;
	}

	public void setQuantity(Double quantity) {
		this.quantity = quantity;
	}

	public String getFromWarehouseCode() {
		return fromWarehouseCode;
	}

	public void setFromWarehouseCode(String fromWarehouseCode) {
		this.fromWarehouseCode = fromWarehouseCode;
	}

	public String getWarehouseCode() {
		return warehouseCode;
	}

	public void setWarehouseCode(String warehouseCode) {
		this.warehouseCode = warehouseCode;
	}

	public List<BatchNumber> getBatchNumbers() {
		return batchNumbers;
	}

	public void setBatchNumbers(List<BatchNumber> batchNumbers) {
		this.batchNumbers = batchNumbers;
	}

	public List<SerialNumber> getSerialNumbers() {
		return serialNumbers;
	}

	public void setSerialNumbers(List<SerialNumber> serialNumbers) {
		this.serialNumbers = serialNumbers;
	}

	public String getuQcNum() {
		return uQcNum;
	}

	public void setuQcNum(String uQcNum) {
		this.uQcNum = uQcNum;
	}

	public String getuGrnEntry() {
		return uGrnEntry;
	}

	public void setuGrnEntry(String uGrnEntry) {
		this.uGrnEntry = uGrnEntry;
	}

	public String getuGrnNum() {
		return uGrnNum;
	}

	public void setuGrnNum(String uGrnNum) {
		this.uGrnNum = uGrnNum;
	}

}
