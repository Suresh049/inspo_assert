package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity(name = "tbl_timeZone")
public class TimeZone extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	@Id
	private String timeZoneId;
	private String timeZoneCode;
	private String timeZoneName;

	public String getTimeZoneId() {
		return timeZoneId;
	}

	public void setTimeZoneId(String timeZoneId) {
		this.timeZoneId = timeZoneId;
	}

	public String getTimeZoneCode() {
		return timeZoneCode;
	}

	public void setTimeZoneCode(String timeZoneCode) {
		this.timeZoneCode = timeZoneCode;
	}

	public String getTimeZoneName() {
		return timeZoneName;
	}

	public void setTimeZoneName(String timeZoneName) {
		this.timeZoneName = timeZoneName;
	}

}
