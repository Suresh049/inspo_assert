package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_sellAsset")
public class SellAsset {
	
	public SellAsset() {
		super();
	}

	public SellAsset(String id, Date saledOn, String soldTo, String amount, String assetId) {
		super();
		this.id = id;
		this.saledOn = saledOn;
		this.soldTo = soldTo;
		this.amount = amount;
		this.assetId = assetId;
	}

	@Id
	private String id;
	
	private Date saledOn;
	
	private String soldTo;
	
	private String amount;
		
	private String assetId;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public Date getSaledOn() {
		return saledOn;
	}

	public void setSaledOn(Date saledOn) {
		this.saledOn = saledOn;
	}

	public String getSoldTo() {
		return soldTo;
	}

	public void setSoldTo(String soldTo) {
		this.soldTo = soldTo;
	}

	public String getAmount() {
		return amount;
	}

	public void setAmount(String amount) {
		this.amount = amount;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}
	
	
	
	
}
