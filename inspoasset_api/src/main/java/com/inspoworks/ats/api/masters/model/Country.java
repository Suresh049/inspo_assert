package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.base.util.CommonUtil;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_country")
public class Country extends BaseModel {
	private static final long serialVersionUID = 1L;

	@Id
	protected String id;

	@Column(name = Constants.COUNTRYCODE)
	protected String countryCode;

	@Column(name = Constants.COUNTRYNAME)
	protected String countryName;
	@Column(name = "status", nullable = false)
private String status = "Active";

public String getStatus() { return status; }
public void setStatus(String status) { this.status = status; }

	public String getCountryCode() {
		return countryCode;
	}

	public void setCountryCode(String countryCode) {
		this.countryCode = countryCode;
	}

	public String getCountryName() {
		return countryName != null ? CommonUtil.firstLetterCapital(countryName) : countryName;
	}

	public void setCountryName(String countryName) {
		this.countryName = countryName;
	}

	public static long getSerialversionuid() {
		return serialVersionUID;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

}
