package com.inspoworks.ats.api.quantity.model;

import java.math.BigDecimal;

public class SpareItem {

    private String ItemCode;
    private String ItemName;
    private String ItmsGrpNam;
    private Double OnHand;
    private String WhsCode;
    private BigDecimal AvgPrice;
    
	public String getItemCode() {
		return ItemCode;
	}
	public void setItemCode(String itemCode) {
		ItemCode = itemCode;
	}
	public String getItemName() {
		return ItemName;
	}
	public void setItemName(String itemName) {
		ItemName = itemName;
	}
	public String getItmsGrpNam() {
		return ItmsGrpNam;
	}
	public void setItmsGrpNam(String itmsGrpNam) {
		ItmsGrpNam = itmsGrpNam;
	}
	public Double getOnHand() {
		return OnHand;
	}
	public void setOnHand(Double onHand) {
		OnHand = onHand;
	}
	public String getWhsCode() {
		return WhsCode;
	}
	public void setWhsCode(String whsCode) {
		WhsCode = whsCode;
	}
	public BigDecimal getAvgPrice() {
		return AvgPrice;
	}
	public void setAvgPrice(BigDecimal avgPrice) {
		AvgPrice = avgPrice;
	}

    
}
