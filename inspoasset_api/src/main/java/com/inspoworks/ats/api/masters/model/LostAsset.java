package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity

@Table(name = "tbl_lost_asset")
public class LostAsset {

	@Id
	private String id;
	private Date lostDate;
	private String notes;
	private String assetId;

	public LostAsset(String id, Date lostDate, String notes, String assetId) {
		super();
		this.id = id;
		this.lostDate = lostDate;
		this.notes = notes;
		this.assetId = assetId;
	}

	public LostAsset() {
		super();

	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public Date getLostDate() {
		return lostDate;
	}

	public void setLostDate(Date lostDate) {
		this.lostDate = lostDate;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

}
