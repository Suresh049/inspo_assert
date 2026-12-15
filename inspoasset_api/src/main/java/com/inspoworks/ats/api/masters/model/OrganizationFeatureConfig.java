package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

@Entity
@Table(name = "tbl_organization_feature_config")
public class OrganizationFeatureConfig extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "configId")
	private String configId;

	@Column(name = "orgId", nullable = false)
	private String orgId;

	@Column(name = "featureCode", nullable = false)
	private String featureCode;

	@Column(name = "isEnabled")
	private Boolean isEnabled;

	@Column(name = "industry")
	private String industry;

	@Column(name = "configJson", length = 4000)
	private String configJson;

	@Column(name = "enabledBy")
	private String enabledBy;

	@Column(name = "enabledDate")
	@Temporal(TemporalType.DATE)
	private Date enabledDate;

	@Column(name = "notes", length = 1000)
	private String notes;

	public String getConfigId() {
		return configId;
	}

	public void setConfigId(String configId) {
		this.configId = configId;
	}

	public String getOrgId() {
		return orgId;
	}

	public void setOrgId(String orgId) {
		this.orgId = orgId;
	}

	public String getFeatureCode() {
		return featureCode;
	}

	public void setFeatureCode(String featureCode) {
		this.featureCode = featureCode;
	}

	public Boolean getIsEnabled() {
		return isEnabled;
	}

	public void setIsEnabled(Boolean isEnabled) {
		this.isEnabled = isEnabled;
	}

	public String getIndustry() {
		return industry;
	}

	public void setIndustry(String industry) {
		this.industry = industry;
	}

	public String getConfigJson() {
		return configJson;
	}

	public void setConfigJson(String configJson) {
		this.configJson = configJson;
	}

	public String getEnabledBy() {
		return enabledBy;
	}

	public void setEnabledBy(String enabledBy) {
		this.enabledBy = enabledBy;
	}

	public Date getEnabledDate() {
		return enabledDate;
	}

	public void setEnabledDate(Date enabledDate) {
		this.enabledDate = enabledDate;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

}
