package com.inspoworks.ats.api.masters.model;

import java.util.ArrayList;
import java.util.List;

import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.dto.AssetDataDto;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "tbl_inspection_form")
public class InspectionForm extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "form_id", unique = true)
	private String formId;

	@Column(name = "name", nullable = false)
	private String name;

	@Column(name = "description", length = 2000)
	private String description;

	@Column(name = "version")
	private Integer version = 1;

	@Column(name = "status", length = 20)
	private String status = "ACTIVE";

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "tbl_inspection_form_asset", joinColumns = @JoinColumn(name = "form_id"))

	@Column(name = "asset_id")
	private List<String> assetIds = new ArrayList<>();

	@Transient
	private List<InspectionFormItem> items = new ArrayList<>();

	@Transient
	private Integer itemCount;
	@Transient
	private List<AssetDataDto> assetData;

	public List<AssetDataDto> getAssetData() {
		return assetData;
	}

	public void setAssetData(List<AssetDataDto> assetData) {
		this.assetData = assetData;
	}

	public List<String> getAssetIds() {
		return assetIds;
	}

	public void setAssetIds(List<String> assetIds) {
		this.assetIds = assetIds;
	}

	public Integer getItemCount() {
		return itemCount;
	}

	public void setItemCount(Integer itemCount) {
		this.itemCount = itemCount;
	}

	public String getFormId() {
		return formId;
	}

	public void setFormId(String formId) {
		this.formId = formId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Integer getVersion() {
		return version;
	}

	public void setVersion(Integer version) {
		this.version = version;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public List<InspectionFormItem> getItems() {
		return items;
	}

	public void setItems(List<InspectionFormItem> items) {
		this.items = items;
	}
	
	
}
