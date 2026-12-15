package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.base.util.CommonUtil;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;


@Entity
@Table(name  ="tbl_state")
public class State extends BaseModel{
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name =Constants.ID)
	protected String id;
	
	@Column(name =Constants.COUNTRYCODE)
	protected String countryCode;
	
	@Column(name=Constants.STATECODE)
	protected String stateCode;
	
	@Column(name=Constants.STATENAME)
	protected String stateName;
	@Column(name = "status", nullable = false)
private String status = "Active";

public String getStatus() { return status; }
public void setStatus(String status) { this.status = status; }
	
	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getCountryCode() {
		return countryCode;
	}

	public void setCountryCode(String countryCode) {
		this.countryCode = countryCode;
	}

	public String getStateCode() {
		return stateCode;
	}

	public void setStateCode(String stateCode) {
		this.stateCode = stateCode;
	}

	public String getStateName() {
		return stateName!=null?CommonUtil.firstLetterCapital(stateName):stateName;
	}

	public void setStateName(String stateName) {
		this.stateName = stateName;
	}

	public static long getSerialversionuid() {
		return serialVersionUID;
	}

	
		
	

}
