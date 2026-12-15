package com.inspoworks.ats.api.almaha;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public class StockTransferRequest {
	@JsonProperty("DocDate")
	private String docDate;
	@JsonProperty("fromWarehouse")
	private String FromWarehouse;
	@JsonProperty("ToWarehouse")
	private String toWarehouse;
	@JsonProperty("Comments")
	private String comments;
	@JsonProperty("StockTransferLines")
	private List<StockTransferLine> stockTransferLines;

	public String getDocDate() {
		return docDate;
	}

	public void setDocDate(String docDate) {
		this.docDate = docDate;
	}

	public String getFromWarehouse() {
		return FromWarehouse;
	}

	public void setFromWarehouse(String fromWarehouse) {
		FromWarehouse = fromWarehouse;
	}

	public String getToWarehouse() {
		return toWarehouse;
	}

	public void setToWarehouse(String toWarehouse) {
		this.toWarehouse = toWarehouse;
	}

	public String getComments() {
		return comments;
	}

	public void setComments(String comments) {
		this.comments = comments;
	}

	public List<StockTransferLine> getStockTransferLines() {
		return stockTransferLines;
	}

	public void setStockTransferLines(List<StockTransferLine> stockTransferLines) {
		this.stockTransferLines = stockTransferLines;
	}

}
