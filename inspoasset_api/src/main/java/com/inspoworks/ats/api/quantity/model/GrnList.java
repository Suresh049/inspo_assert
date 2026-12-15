package com.inspoworks.ats.api.quantity.model;

import java.util.Date;

public class GrnList {

	private Integer docNum;
	private Integer docEntry;
	private String cardName;
	private String docDate;
	private String productionNo;

	private Date documentDate;


	public GrnList(Integer docNum, String cardName) {
		super();
		this.docNum = docNum;
		this.cardName = cardName;
	}

	public GrnList(Integer docNum, String cardName, String docDate) {
		super();
		this.docNum = docNum;
		this.cardName = cardName;
		this.docDate = docDate;
	}

	public GrnList(Integer docNum, String cardName, String docDate, String productionNo) {
		super();
		this.docNum = docNum;
		this.cardName = cardName;
		this.docDate = docDate;
		this.productionNo = productionNo;
	}
 
	
	public GrnList(Integer docNum, Integer docEntry, String cardName, String docDate, String productionNo) {
		super();
		this.docNum = docNum;
		this.docEntry = docEntry;
		this.cardName = cardName;
		this.docDate = docDate;
		this.productionNo = productionNo;
	}

	public GrnList(Integer docNum, Integer docEntry, String cardName, String docDate, String productionNo,
			Date documentDate) {
		super();
		this.docNum = docNum;
		this.docEntry = docEntry;
		this.cardName = cardName;
		this.docDate = docDate;
		this.productionNo = productionNo;
		this.documentDate = documentDate;
	}

	public Integer getDocNum() {
		return docNum;
	}
	public void setDocNum(Integer docNum) {
		this.docNum = docNum;
	}
	public String getCardName() {
		return cardName;
	}
	public void setCardName(String cardName) {
		this.cardName = cardName;
	}
	public Date getDocumentDate() {
		return documentDate;
	}
	public void setDocumentDate(Date documentDate) {
		this.documentDate = documentDate;
	}
	public String getDocDate() {
		return docDate;
	}
	public void setDocDate(String docDate) {
		this.docDate = docDate;
	}
	public String getProductionNo() {
		return productionNo;
	}
	public void setProductionNo(String productionNo) {
		this.productionNo = productionNo;
	}

	public Integer getDocEntry() {
		return docEntry;
	}

	public void setDocEntry(Integer docEntry) {
		this.docEntry = docEntry;
	}
	
	
}
