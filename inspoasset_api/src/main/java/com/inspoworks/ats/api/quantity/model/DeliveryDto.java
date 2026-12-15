package com.inspoworks.ats.api.quantity.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class DeliveryDto {
	@JsonProperty("DocEntry")
	private Integer docEntry;
	@JsonProperty("DocNum")
	private Integer docNum;
	@JsonProperty("CardCode")
	private String cardCode;
	@JsonProperty("CardName")
	private String cardName;
	@JsonProperty("DocDate")
	private String docDate;

	public Integer getDocEntry() {
		return docEntry;
	}

	public void setDocEntry(Integer docEntry) {
		this.docEntry = docEntry;
	}

	public Integer getDocNum() {
		return docNum;
	}

	public void setDocNum(Integer docNum) {
		this.docNum = docNum;
	}

	public String getCardCode() {
		return cardCode;
	}

	public void setCardCode(String cardCode) {
		this.cardCode = cardCode;
	}

	public String getCardName() {
		return cardName;
	}

	public void setCardName(String cardName) {
		this.cardName = cardName;
	}

	public String getDocDate() {
		return docDate;
	}

	public void setDocDate(String docDate) {
		this.docDate = docDate;
	}

}
