package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.base.util.CommonUtil;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_city")
public class City extends BaseModel {
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = Constants.ID)
	protected String id;

	@Column(name = Constants.COUNTRYCODE)
	protected String countryCode;

	@Column(name = Constants.STATECODE)
	protected String stateCode;

	@Column(name = Constants.CITYCODE)
	protected String cityCode;

	@Column(name = Constants.CITYNAME)
	protected String cityName;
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

	public String getCityCode() {
		return cityCode;
	}

	public void setCityCode(String cityCode) {
		this.cityCode = cityCode;
	}

	public String getCityName() {
		return cityName != null ? CommonUtil.firstLetterCapital(cityName) : cityName;
	}

	public void setCityName(String cityName) {
		this.cityName = cityName;
	}

	public static long getSerialversionuid() {
		return serialVersionUID;
	}

}
