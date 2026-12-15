package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity

@Table(name = "tbl_dispose_asset")
public class DisposeAsset {

	@Id
	private String id;
	
	private Date disposedOn;
	
	private String disposedTo;
	
	private String notes;
	
	private String assetId;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public Date getDisposedOn() {
		return disposedOn;
	}

	public void setDisposedOn(Date disposedOn) {
		this.disposedOn = disposedOn;
	}

	public String getDisposedTo() {
		return disposedTo;
	}

	public void setDisposedTo(String disposedTo) {
		this.disposedTo = disposedTo;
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

	public DisposeAsset(String id, Date disposedOn, String disposedTo, String notes, String assetId) {
		super();
		this.id = id;
		this.disposedOn = disposedOn;
		this.disposedTo = disposedTo;
		this.notes = notes;
		this.assetId = assetId;
	}
	
	
	public DisposeAsset() {
		super();
	}
	
	
	
	
}
