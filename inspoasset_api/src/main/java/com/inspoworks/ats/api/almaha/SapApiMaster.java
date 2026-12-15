package com.inspoworks.ats.api.almaha;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.*;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_sap_api_master")
public class SapApiMaster extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(name = "api_url")
	private String apiUrl;

	@Column(name = "api_method")
	private String apiMethod;

	@Column(name = "username")
	private String username;

	@Column(name = "password")
	private String password;

	@Column(name = "company_db")
	private String companyDb;

	@Column(name = "select_value")
	private String selectValue;

	@Column(name = "fillter_value")
	private String fillterValue;

	@Column(name = "skip")
	private int skip;
	
	@Column(name = "service")
	private String service;

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getApiUrl() {
		return apiUrl == null ? null : apiUrl.trim();
	}

	public void setApiUrl(String apiUrl) {
		this.apiUrl = apiUrl;
	}

	public String getApiMethod() {
		return apiMethod;
	}

	public void setApiMethod(String apiMethod) {
		this.apiMethod = apiMethod;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getCompanyDb() {
		return companyDb;
	}

	public void setCompanyDb(String companyDb) {
		this.companyDb = companyDb;
	}

	public String getSelectValue() {
		return selectValue;
	}

	public void setSelectValue(String selectValue) {
		this.selectValue = selectValue;
	}

	public String getFillterValue() {
		return fillterValue;
	}

	public void setFillterValue(String fillterValue) {
		this.fillterValue = fillterValue;
	}

	public int getSkip() {
		return skip;
	}

	public void setSkip(int skip) {
		this.skip = skip;
	}

	public String getService() {
		return service;
	}

	public void setService(String service) {
		this.service = service;
	}

}
