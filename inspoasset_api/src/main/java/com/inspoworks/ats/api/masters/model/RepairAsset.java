package com.inspoworks.ats.api.masters.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_repair_asset")
public class RepairAsset {

	@Id
	private String id;

	private String scheduledOn;

	private String assignedTo;

	private String completedOn;

	private String cost;

	private String notes;

	private String assetId;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getScheduledOn() {
		return scheduledOn;
	}

	public void setScheduledOn(String scheduledOn) {
		this.scheduledOn = scheduledOn;
	}

	public String getAssignedTo() {
		return assignedTo;
	}

	public void setAssignedTo(String assignedTo) {
		this.assignedTo = assignedTo;
	}

	public String getCompletedOn() {
		return completedOn;
	}

	public void setCompletedOn(String completedOn) {
		this.completedOn = completedOn;
	}

	public String getCost() {
		return cost;
	}

	public void setCost(String cost) {
		this.cost = cost;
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

	public RepairAsset(String id, String scheduledOn, String assignedTo, String completedOn, String cost, String notes,
			String assetId) {
		super();
		this.id = id;
		this.scheduledOn = scheduledOn;
		this.assignedTo = assignedTo;
		this.completedOn = completedOn;
		this.cost = cost;
		this.notes = notes;
		this.assetId = assetId;
	}

	public RepairAsset() {
		super();

	}

}
