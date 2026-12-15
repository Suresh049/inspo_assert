package com.inspoworks.ats.api.masters.dto;

import java.util.Date;
import java.util.List;

import com.inspoworks.ats.api.model.Asset;

public class AssetDTO {
	
	private Asset assets;
	private String purchasedFrom;
	private Date purchasedOn;
	private String assetTag;
	private String assetName;
	private String description;
	private double purchasedCost;
	private String assetId; 
	private String assetImage;
	private String category;
	private String assetState;
	private String site;
	private String model;
	private String manufacturer;
	private String serialNumber; 
	private String vendor;
	private int cost;
	private String department;
	private String building;
	private String room;
	private String assignedTo;
	private String fundingSource;
	private Date dueDate;
	private Date lastScannedDate;
	private Date disposedDate;
	private Date dateAcquired;
	private String depreciationMethod;
	private double salvageValue;
	private int assetLife;
	private boolean depreciation;
	private List<String> associate;

	private int depreciateRate;

	private String siteName;

	private String roomName;

	private String buildingName;

	private String modelName;

	private String manfacturerName;

	private String departmentName;

	private String vendorName;

	private String sourceName;

	private String stateName;
	private String categoryName;
	private String status;
	public Asset getAssets() {
		return assets;
	}
	public void setAssets(Asset assets) {
		this.assets = assets;
	}
	public String getPurchasedFrom() {
		return purchasedFrom;
	}
	public void setPurchasedFrom(String purchasedFrom) {
		this.purchasedFrom = purchasedFrom;
	}
	public Date getPurchasedOn() {
		return purchasedOn;
	}
	public void setPurchasedOn(Date purchasedOn) {
		this.purchasedOn = purchasedOn;
	}
	public String getAssetTag() {
		return assetTag;
	}
	public void setAssetTag(String assetTag) {
		this.assetTag = assetTag;
	}
	public String getAssetName() {
		return assetName;
	}
	public void setAssetName(String assetName) {
		this.assetName = assetName;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	public double getPurchasedCost() {
		return purchasedCost;
	}
	public void setPurchasedCost(double purchasedCost) {
		this.purchasedCost = purchasedCost;
	}
	public String getAssetId() {
		return assetId;
	}
	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}
	public String getAssetImage() {
		return assetImage;
	}
	public void setAssetImage(String assetImage) {
		this.assetImage = assetImage;
	}
	public String getCategory() {
		return category;
	}
	public void setCategory(String category) {
		this.category = category;
	}
	public String getAssetState() {
		return assetState;
	}
	public void setAssetState(String assetState) {
		this.assetState = assetState;
	}
	public String getSite() {
		return site;
	}
	public void setSite(String site) {
		this.site = site;
	}
	public String getModel() {
		return model;
	}
	public void setModel(String model) {
		this.model = model;
	}
	public String getManufacturer() {
		return manufacturer;
	}
	public void setManufacturer(String manufacturer) {
		this.manufacturer = manufacturer;
	}
	public String getSerialNumber() {
		return serialNumber;
	}
	public void setSerialNumber(String serialNumber) {
		this.serialNumber = serialNumber;
	}
	public String getVendor() {
		return vendor;
	}
	public void setVendor(String vendor) {
		this.vendor = vendor;
	}
	public int getCost() {
		return cost;
	}
	public void setCost(int cost) {
		this.cost = cost;
	}
	public String getDepartment() {
		return department;
	}
	public void setDepartment(String department) {
		this.department = department;
	}
	public String getBuilding() {
		return building;
	}
	public void setBuilding(String building) {
		this.building = building;
	}
	public String getRoom() {
		return room;
	}
	public void setRoom(String room) {
		this.room = room;
	}
	public String getAssignedTo() {
		return assignedTo;
	}
	public void setAssignedTo(String assignedTo) {
		this.assignedTo = assignedTo;
	}
	public String getFundingSource() {
		return fundingSource;
	}
	public void setFundingSource(String fundingSource) {
		this.fundingSource = fundingSource;
	}
	public Date getDueDate() {
		return dueDate;
	}
	public void setDueDate(Date dueDate) {
		this.dueDate = dueDate;
	}
	public Date getLastScannedDate() {
		return lastScannedDate;
	}
	public void setLastScannedDate(Date lastScannedDate) {
		this.lastScannedDate = lastScannedDate;
	}
	public Date getDisposedDate() {
		return disposedDate;
	}
	public void setDisposedDate(Date disposedDate) {
		this.disposedDate = disposedDate;
	}
	public Date getDateAcquired() {
		return dateAcquired;
	}
	public void setDateAcquired(Date dateAcquired) {
		this.dateAcquired = dateAcquired;
	}
	public String getDepreciationMethod() {
		return depreciationMethod;
	}
	public void setDepreciationMethod(String depreciationMethod) {
		this.depreciationMethod = depreciationMethod;
	}
	public double getSalvageValue() {
		return salvageValue;
	}
	public void setSalvageValue(double salvageValue) {
		this.salvageValue = salvageValue;
	}
	public int getAssetLife() {
		return assetLife;
	}
	public void setAssetLife(int assetLife) {
		this.assetLife = assetLife;
	}
	public boolean isDepreciation() {
		return depreciation;
	}
	public void setDepreciation(boolean depreciation) {
		this.depreciation = depreciation;
	}
	public List<String> getAssociate() {
		return associate;
	}
	public void setAssociate(List<String> associate) {
		this.associate = associate;
	}
	public int getDepreciateRate() {
		return depreciateRate;
	}
	public void setDepreciateRate(int depreciateRate) {
		this.depreciateRate = depreciateRate;
	}
	public String getSiteName() {
		return siteName;
	}
	public void setSiteName(String siteName) {
		this.siteName = siteName;
	}
	public String getRoomName() {
		return roomName;
	}
	public void setRoomName(String roomName) {
		this.roomName = roomName;
	}
	public String getBuildingName() {
		return buildingName;
	}
	public void setBuildingName(String buildingName) {
		this.buildingName = buildingName;
	}
	public String getModelName() {
		return modelName;
	}
	public void setModelName(String modelName) {
		this.modelName = modelName;
	}
	public String getManfacturerName() {
		return manfacturerName;
	}
	public void setManfacturerName(String manfacturerName) {
		this.manfacturerName = manfacturerName;
	}
	public String getDepartmentName() {
		return departmentName;
	}
	public void setDepartmentName(String departmentName) {
		this.departmentName = departmentName;
	}
	public String getVendorName() {
		return vendorName;
	}
	public void setVendorName(String vendorName) {
		this.vendorName = vendorName;
	}
	public String getSourceName() {
		return sourceName;
	}
	public void setSourceName(String sourceName) {
		this.sourceName = sourceName;
	}
	public String getStateName() {
		return stateName;
	}
	public void setStateName(String stateName) {
		this.stateName = stateName;
	}
	public String getCategoryName() {
		return categoryName;
	}
	public void setCategoryName(String categoryName) {
		this.categoryName = categoryName;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}

	public AssetDTO() {
	}

	public AssetDTO(Asset assets, String purchasedFrom, Date purchasedOn, String assetTag, String assetName, String description, double purchasedCost, String assetId, String assetImage, String category, String assetState, String site, String model, String manufacturer, String serialNumber, String vendor, int cost, String department, String building, String room, String assignedTo, String fundingSource, Date dueDate, Date lastScannedDate, Date disposedDate, Date dateAcquired, String depreciationMethod, double salvageValue, int assetLife, boolean depreciation, List<String> associate, int depreciateRate, String siteName, String roomName, String buildingName, String modelName, String manfacturerName, String departmentName, String vendorName, String sourceName, String stateName, String categoryName, String status) {
		this.assets = assets;
		this.purchasedFrom = purchasedFrom;
		this.purchasedOn = purchasedOn;
		this.assetTag = assetTag;
		this.assetName = assetName;
		this.description = description;
		this.purchasedCost = purchasedCost;
		this.assetId = assetId;
		this.assetImage = assetImage;
		this.category = category;
		this.assetState = assetState;
		this.site = site;
		this.model = model;
		this.manufacturer = manufacturer;
		this.serialNumber = serialNumber;
		this.vendor = vendor;
		this.cost = cost;
		this.department = department;
		this.building = building;
		this.room = room;
		this.assignedTo = assignedTo;
		this.fundingSource = fundingSource;
		this.dueDate = dueDate;
		this.lastScannedDate = lastScannedDate;
		this.disposedDate = disposedDate;
		this.dateAcquired = dateAcquired;
		this.depreciationMethod = depreciationMethod;
		this.salvageValue = salvageValue;
		this.assetLife = assetLife;
		this.depreciation = depreciation;
		this.associate = associate;
		this.depreciateRate = depreciateRate;
		this.siteName = siteName;
		this.roomName = roomName;
		this.buildingName = buildingName;
		this.modelName = modelName;
		this.manfacturerName = manfacturerName;
		this.departmentName = departmentName;
		this.vendorName = vendorName;
		this.sourceName = sourceName;
		this.stateName = stateName;
		this.categoryName = categoryName;
		this.status = status;
	}

}
