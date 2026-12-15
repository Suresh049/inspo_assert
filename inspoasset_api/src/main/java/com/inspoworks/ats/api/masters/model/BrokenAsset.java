package com.inspoworks.ats.api.masters.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_brokenAsset")
public class BrokenAsset {

	@Id
	private String id;

	private String dateBroken;

	private String notes;

	private String assetId;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getDateBroken() {
		return dateBroken;
	}

	public void setDateBroken(String dateBroken) {
		this.dateBroken = dateBroken;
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

	public BrokenAsset(String id, String dateBroken, String notes, String assetId) {
		super();
		this.id = id;
		this.dateBroken = dateBroken;
		this.notes = notes;
		this.assetId = assetId;
	}

	public BrokenAsset() {
		super();

	}

}
