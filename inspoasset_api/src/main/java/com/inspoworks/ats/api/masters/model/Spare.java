package com.inspoworks.ats.api.masters.model;

 import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table; 
import jakarta.persistence.Transient;


@Entity
@Table(name = "tbl_spare")
public class Spare  extends BaseModel {
	
	
	private static final long serialVersionUID = 1L;

	
	@Id
 	private String spareId;  
	private String assetId; 
	private String partName; 
	private String partNumber; 
	private String partPrice; 
	private String partQuantity; 
	private String site; 
	private String vendor; 
	private String category;
	private String status;

	@Column(name = "description",length = 600)
	protected String description;
	


	@Transient
	private String vendorName;

	public String getVendorName() { return vendorName; }
	public void setVendorName(String vendorName) { this.vendorName = vendorName; }
	
	public String getSpareId() {
		return spareId;
	}
	public void setSpareId(String spareId) {
		this.spareId = spareId;
	}
	public String getPartName() {
		return partName;
	}
	public void setPartName(String partName) {
		this.partName = partName;
	}
	public String getPartNumber() {
		return partNumber;
	}
	public void setPartNumber(String partNumber) {
		this.partNumber = partNumber;
	}
	public String getPartPrice() {
		return partPrice;
	}
	public void setPartPrice(String partPrice) {
		this.partPrice = partPrice;
	}
	public String getPartQuantity() {
		return partQuantity;
	}
	public void setPartQuantity(String partQuantity) {
		this.partQuantity = partQuantity;
	}
	public String getSite() {
		return site;
	}
	public void setSite(String site) {
		this.site = site;
	}
	public String getVendor() {
		return vendor;
	}
	public void setVendor(String vendor) {
		this.vendor = vendor;
	}
	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	 
	@Override
	public String toString() {
		return "Spare [spareId=" + spareId + ", assetId=" + assetId + ", partName=" + partName + ", partNumber="
				+ partNumber + ", partPrice=" + partPrice + ", partQuantity=" + partQuantity + ", site=" + site
				+ ", vendor=" + vendor + ", category=" + category + "]";
	}
	public String getAssetId() {
		return assetId;
	}
	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

}
