package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_industry_feature_preset")
public class IndustryFeaturePreset extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "presetId")
	private String presetId;

	@Column(name = "industry", nullable = false, unique = true)
	private String industry;

	@Column(name = "presetName", nullable = false)
	private String presetName;

	@Column(name = "description", length = 2000)
	private String description;

	@Column(name = "featureConfigJson", length = 4000)
	private String featureConfigJson;

	public String getPresetId() {
		return presetId;
	}

	public void setPresetId(String presetId) {
		this.presetId = presetId;
	}

	public String getIndustry() {
		return industry;
	}

	public void setIndustry(String industry) {
		this.industry = industry;
	}

	public String getPresetName() {
		return presetName;
	}

	public void setPresetName(String presetName) {
		this.presetName = presetName;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getFeatureConfigJson() {
		return featureConfigJson;
	}

	public void setFeatureConfigJson(String featureConfigJson) {
		this.featureConfigJson = featureConfigJson;
	}

}
