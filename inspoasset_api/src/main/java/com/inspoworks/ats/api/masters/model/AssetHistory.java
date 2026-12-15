package com.inspoworks.ats.api.masters.model;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id; 
import com.inspoworks.ats.api.base.model.BaseModel;

@Entity
@Table(name  = "tbl_time_line_history")
public class AssetHistory extends BaseModel {
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	private String timelineId;
	
	private String assetId;
	
	private String modified;
	
    private String changeFrom;
    
    private String changeTo;
    
    private LocalDateTime changeOn;
    
    private String actionBy;
    
    private String event;

    
	public String getTimelineId() {
		return timelineId;
	}

	public void setTimelineId(String timelineId) {
		this.timelineId = timelineId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public String getModified() {
		return modified;
	}

	public void setModified(String modified) {
		this.modified = modified;
	}

	public String getChangeFrom() {
		return changeFrom;
	}

	public void setChangeFrom(String changeFrom) {
		this.changeFrom = changeFrom;
	}

	public String getChangeTo() {
		return changeTo;
	}

	public void setChangeTo(String changeTo) {
		this.changeTo = changeTo;
	}

	public LocalDateTime getChangeOn() {
		return changeOn;
	}

	public void setChangeOn(LocalDateTime changeOn) {
		this.changeOn = changeOn;
	}

	public String getEvent() {
		return event;
	}

	public void setEvent(String event) {
		this.event = event;
	}

	public String getActionBy() {
		return actionBy;
	}

	public void setActionBy(String actionBy) {
		this.actionBy = actionBy;
	}
	
    
}
