package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_contract_Type")
public class ContractType extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "contractTypeId")
	private String contractTypeId;

	@Column(name = "contractTypeName")
	private String contractTypeName;

	@Column(name = "category")
	private String category;

	@Column(columnDefinition = "TEXT")
    private String description;

	@Column(name = "validity")
	private Date validity;

	@Column(name = "renewalRule")
	private String renewalRule;

	@Column(name = "status")
	private String status;
	 @Column(name = "asset_type_id")
    private String assetTypeId;
     @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "asset_type_id", insertable = false, updatable = false)
    private AssetType assetType;  
  
	@jakarta.persistence.Transient 
    private String categoryName;

	public String getCategoryName() {
		return categoryName;
	}

	public void setCategoryName(String categoryName) { this.categoryName = categoryName; } 
	
    
    public AssetType getAssetType() {
        return assetType;
    }

    public void setAssetType(AssetType assetType) {
        this.assetType = assetType;
    }
      public String getAssetTypeId() {
        return assetTypeId;
    }

    public void setAssetTypeId(String assetTypeId) {
        this.assetTypeId = assetTypeId;
    }

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public static long getSerialversionuid() {
		return serialVersionUID;
	}

	public String getContractTypeId() {
		return contractTypeId;
	}

	public void setContractTypeId(String contractTypeId) {
		this.contractTypeId = contractTypeId;
	}

	public String getContractTypeName() {
		return contractTypeName;
	}

	public void setContractTypeName(String contractTypeName) {
		this.contractTypeName = contractTypeName;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public Date getValidity() {
		return validity;
	}

	public void setValidity(Date validity) {
		this.validity = validity;
	}

	public String getRenewalRule() {
		return renewalRule;
	}

	public void setRenewalRule(String renewalRule) {
		this.renewalRule = renewalRule;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

}
