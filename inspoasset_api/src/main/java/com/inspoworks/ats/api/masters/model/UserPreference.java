package com.inspoworks.ats.api.masters.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Id;
import com.inspoworks.ats.api.base.constant.Constants;

@Entity
@Table(name  = "tbl_user_preference") 
public class UserPreference {

	
	@Id
	@Column(name = Constants.PREFERENCEID)
    private String preferenceId;

	@Column(name= "user_id")
	private String userId;
	
	@Column(name=Constants.LANGUAGE)
	private String language;
	
	@Column(name=Constants.DATEFORMAT)
	private String dateFormat; 
	
	@Column(name=Constants.CURRENCY)
	private String currency;
	
	@Column(name=Constants.TIMEZONE)
	private String timeZone; 
	
	@Column(name = "warrantyAlert")
	private long warrantyAlert;
	
	@Transient
	private LocalDateTime date = LocalDateTime.now();
	
	@Transient
	private String Format;

	public String getPreferenceId() {
		return preferenceId;
	}

	public void setPreferenceId(String preferenceId) {
		this.preferenceId = preferenceId;
	}

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public String getLanguage() {
		return language;
	}

	public void setLanguage(String language) {
		this.language = language;
	}

	public String getDateFormat() {
		return dateFormat;
	}

	public void setDateFormat(String dateFormat) {
		this.dateFormat = dateFormat;
	}

	public String getCurrency() {
		return currency;
	}

	public void setCurrency(String currency) {
		this.currency = currency;
	}

	public String getTimeZone() {
		return timeZone;
	}

	public void setTimeZone(String timeZone) {
		this.timeZone = timeZone;
	}

	public long getWarrantyAlert() {
		return warrantyAlert;
	}

	public void setWarrantyAlert(long warrantyAlert) {
		this.warrantyAlert = warrantyAlert;
	}

	public LocalDateTime getDate() {
		return date;
	}

	public void setDate(LocalDateTime date) {
		this.date = date;
	}

	public String getFormat() {
		return Format;
	}

	public void setFormat(String format) {
		Format = format;
	}

	@Override
	public String toString() {
		return "UserPreference{" +
				"preferenceId='" + preferenceId + '\'' +
				", userId='" + userId + '\'' +
				", language='" + language + '\'' +
				", dateFormat='" + dateFormat + '\'' +
				", currency='" + currency + '\'' +
				", timeZone='" + timeZone + '\'' +
				", warrantyAlert=" + warrantyAlert +
				'}';
	}
	
 
}
