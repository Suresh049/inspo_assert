package com.inspoworks.ats.api.model;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.masters.model.AssetState;
import com.inspoworks.ats.api.masters.model.AssetType;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "tbl_assets")
public class Asset extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	/**
	 * 
	 */

	@Id
	@Column(name = Constants.ASSETID)
	private String assetId;

	@Column(name = Constants.ASSETTAG)
	private String assetTag;

	@Column(name = Constants.ASSETNAME)
	private String assetName;

	@Column(columnDefinition = "TEXT")
    private String description;

	@Column(name = "assetImage")
	private String assetImage;

	@Column(name = "category")
	private String category;

	@Column(name = "assetState")
	private String assetState;

	@Column(name = "site")
	private String site;

	@Column(name = Constants.MODEL)
	private String model;

	@Column(name = Constants.MANUFACTURER)
	private String manufacturer;

	@Column(name = Constants.SERIALNUMBER, unique = true)
	private String serialNumber;

	@Column(name = Constants.PURCHASEDON)
	private LocalDateTime purchasedOn;

	@Column(name = Constants.VENDOR)
	private String vendor;

	@Column(name = "department")
	private String department;

	@Column(name = "building")
	private String building;

	@Column(name = "room")
	private String room;

	@Column(name = "assignedTo")
	private String assignedTo;

	@Column(name = "fundingSource")
	private String fundingSource;

	@Column(name = "dueDate")
	private Date dueDate;

	@Column(name = "lastScannedDate")
	private Date lastScannedDate;

	@Column(name = "disposedDate")
	private Date disposedDate;

	@Column(name = "lifecycleStatus")
	private String lifecycleStatus; // SEIZED, FORFEITED, DISPOSAL_APPROVED, DISPOSED, ACTIVE

	@Column(name = "seizedDate")
	private Date seizedDate; // when asset was seized

	@Column(name = "forfeitedDate")
	private Date forfeitedDate; // when forfeiture occurred

	@Column(name = "disposalApprovedDate")
	private Date disposalApprovedDate; // approval date

	@Column(name = "lifecycleStatusNotes", length = 2000)
	private String lifecycleStatusNotes; // status change notes

	@Column(name = "dateAcquired")
	private Date dateAcquired;

	@Column(name = "depreciationMethod")
	private String depreciationMethod;

	@Column(name = "salvageValue")
	private Double salvageValue;

	@Column(name = "assetLife")
	private Integer assetLife;

	@Column(name = "depreciateRate")
	private Integer depreciateRate;

	@Column(name = "cost")
	private Integer cost;

	@Column(name = "depreciation")
	private boolean depreciation;

	@Column(name = "associate")
	@ElementCollection
	private List<String> associate;

	@Column(name = "asset_type_id")
	private String assetTypeId;

	 @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "asset_type_id", insertable = false, updatable = false)
    private AssetType assetType;  

	    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "assetState", insertable = false, updatable = false)
    private AssetState assetStateObj;  
    
    public AssetType getAssetType() {
        return assetType;
    }

    public void setAssetType(AssetType assetType) {
        this.assetType = assetType;
    }

	@Transient
	private String assetTypeName;

	@Transient
	private String siteName;

	@Transient
	private String roomName;

	@Transient
	private String buildingName;

	@Transient
	private String modelName;

	@Transient
	private String manfacturerName;

	@Transient
	private String departmentName;

	@Transient
	private String vendorName;

	@Transient
	private String sourceName;

	@Transient
	private String stateName;

	@Transient
	private String categoryName;

	@Transient
	private String status;

	@Transient
	private List<FileResponse> files;

	@Transient
	private String notes;

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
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

	public LocalDateTime getPurchasedOn() {
		return purchasedOn;
	}

	public void setPurchasedOn(LocalDateTime purchasedOn) {
		this.purchasedOn = purchasedOn;
	}

	public String getVendor() {
		return vendor;
	}

	public void setVendor(String vendor) {
		this.vendor = vendor;
	}

	public Integer getCost() {
		return cost;
	}

	public void setCost(Integer cost) {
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

	public String getLifecycleStatus() {
		return lifecycleStatus;
	}

	public void setLifecycleStatus(String lifecycleStatus) {
		this.lifecycleStatus = lifecycleStatus;
	}

	public Date getSeizedDate() {
		return seizedDate;
	}

	public void setSeizedDate(Date seizedDate) {
		this.seizedDate = seizedDate;
	}

	public Date getForfeitedDate() {
		return forfeitedDate;
	}

	public void setForfeitedDate(Date forfeitedDate) {
		this.forfeitedDate = forfeitedDate;
	}

	public Date getDisposalApprovedDate() {
		return disposalApprovedDate;
	}

	public void setDisposalApprovedDate(Date disposalApprovedDate) {
		this.disposalApprovedDate = disposalApprovedDate;
	}

	public String getLifecycleStatusNotes() {
		return lifecycleStatusNotes;
	}

	public void setLifecycleStatusNotes(String lifecycleStatusNotes) {
		this.lifecycleStatusNotes = lifecycleStatusNotes;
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

	public Double getSalvageValue() {
		return salvageValue;
	}

	public void setSalvageValue(Double salvageValue) {
		this.salvageValue = salvageValue;
	}

	public Integer getAssetLife() {
		return assetLife;
	}

	public void setAssetLife(Integer assetLife) {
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

	public Integer getDepreciateRate() {
		return depreciateRate;
	}

	public void setDepreciateRate(Integer depreciateRate) {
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

	public List<FileResponse> getFiles() {
		return files;
	}

	public void setFiles(List<FileResponse> files) {
		this.files = files;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o)
			return true;
		if (o == null || getClass() != o.getClass())
			return false;
		Asset asset = (Asset) o;
		return Objects.equals(assetId, asset.assetId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(assetId);
	}

	@Override
	public String toString() {
		return "Asset{" + "assetId='" + assetId + '\'' + ", assetName='" + assetName + '\'' + ", serialNumber='"
				+ serialNumber + '\'' + ", category='" + category + '\'' + ", assetState='" + assetState + '\'' + '}';
	}

	// @OneToOne(mappedBy = "manufacturerAsset")
	// private Manufacturer manufacturerAssetMapping;
	//
	// @OneToOne(mappedBy = "assetStateAsset")
	// private AssetState assetStateAssetMapping;
	//
	// @OneToOne(mappedBy = "vendorAsset")
	// private Vendor vendorAssetMapping;
	//
	// @OneToOne(mappedBy = "departmentAsset")
	// private Department departmentAssetMapping;
	//
	// @OneToOne(mappedBy = "categoryAsset")
	// private AssetClassification categoryAssetMapping;
	//
	// @OneToOne(mappedBy = "auditAsset")
	// private Audit auditAsset;
	//
	// @OneToOne(mappedBy = "depreciationAsset")
	// private Depreciation depreciationAsset;

    public String getAssetTypeName() {
        return assetTypeName;
    }

    public void setAssetTypeName(String assetTypeName) {
        this.assetTypeName = assetTypeName;
    }

    public String getAssetTypeId() {
        return assetTypeId;
    }

    public void setAssetTypeId(String assetTypeId) {
        this.assetTypeId = assetTypeId;
    }


	public AssetState getAssetStateObj() { return assetStateObj; }
    public void setAssetStateObj(AssetState assetStateObj) { this.assetStateObj = assetStateObj; }

    
}
