package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_depreciation")
public class Depreciation extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	private String depreciationId;

	@Column(name = "assetId")
	private String assetId;

	private Double depreciation;

	private Double accDepreciation;

	private Double assetValue;

	private int remainderLife;

	private String year;

	public String getDepreciationId() {
		return depreciationId;
	}

	public void setDepreciationId(String depreciationId) {
		this.depreciationId = depreciationId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public Double getDepreciation() {
		return depreciation;
	}

	public void setDepreciation(Double depreciation) {
		this.depreciation = depreciation;
	}

	public Double getAccDepreciation() {
		return accDepreciation;
	}

	public void setAccDepreciation(Double accDepreciation) {
		this.accDepreciation = accDepreciation;
	}

	public Double getAssetValue() {
		return assetValue;
	}

	public void setAssetValue(Double assetValue) {
		this.assetValue = assetValue;
	}

	public int getRemainderLife() {
		return remainderLife;
	}

	public void setRemainderLife(int remainderLife) {
		this.remainderLife = remainderLife;
	}

	public String getYear() {
		return year;
	}

	public void setYear(String year) {
		this.year = year;
	}

}
