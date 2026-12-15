package com.inspoworks.ats.api.masters.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.Parameter;

import com.inspoworks.ats.api.StringSequenceIdGenerator;
import com.inspoworks.ats.api.base.model.BaseModel;
import jakarta.persistence.Transient;
@Entity
@Table(name = "tbl_room")
public class Room extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1830049679419298951L;

	@Id
	protected String roomId;
	protected String roomName;
	protected String buildingId;
	@Column(name = "status", nullable = false)
private String status = "Active";

public String getStatus() { return status; }
public void setStatus(String status) { this.status = status; }

	@Transient
    private String buildingName; 
	public String getRoomId() {
		return roomId;
	}

	public void setRoomId(String roomId) {
		this.roomId = roomId;
	}

	public String getRoomName() {
		return roomName;
	}

	public void setRoomName(String roomName) {
		this.roomName = roomName;
	}

	public String getBuildingId() {
		return buildingId;
	}

	public void setBuildingId(String buildingId) {
		this.buildingId = buildingId;
	}

	public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }
}
