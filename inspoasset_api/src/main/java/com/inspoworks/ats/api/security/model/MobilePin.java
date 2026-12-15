package com.inspoworks.ats.api.security.model;

 
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import com.inspoworks.ats.api.base.model.BaseModel;
 

@Entity
@Table(name = "tbl_mobile_pin")
public class MobilePin extends BaseModel {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	@Column(name = "id")
	private long id;
	
	@Column(name = "user_id")
	private String userId;
	
	@Column(name = "user_auth_id")
	private String userAuthId; 
	
	@Column(name = "pin")
	private String pin; 
	
	@Column(name = "pin_expiry")
	private String pinExpiry;
	
	@Transient
	private String uid;
	

	@Transient
	private String pass;
	

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public String getUserAuthId() {
		return userAuthId;
	}

	public void setUserAuthId(String userAuthId) {
		this.userAuthId = userAuthId;
	}

	public String getPin() {
		return pin;
	}

	public void setPin(String pin) {
		this.pin = pin;
	}
 

	public String getPinExpiry() {
		return pinExpiry;
	}

	public void setPinExpiry(String pinExpiry) {
		this.pinExpiry = pinExpiry;
	}

	public String getUid() {
		return uid;
	}

	public void setUid(String uid) {
		this.uid = uid;
	}

	public String getPass() {
		return pass;
	}

	public void setPass(String pass) {
		this.pass = pass;
	}

	
	
	
}
