package com.inspoworks.ats.api.masters.model;

import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Transient;

import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.model.Asset;

@Entity
@Table(name  ="tbl_asset_transfer")
public class AssetTransfer extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	private String transferId;

	private String organization;

	private String branchFrom;

	private String branchTo;

	
	 @ElementCollection
    @CollectionTable(
        name = "tbl_asset_transfer_assets",
        joinColumns = @JoinColumn(name = "transfer_id")
    )
    @Column(name = "asset_id")
    private List<String> assetList;

	private String status;

	@Transient
    private String siteId;

	@Transient
    private List<String> assetIds;
	public String getTransferId() {
		return transferId;
	}

	public void setTransferId(String transferId) {
		this.transferId = transferId;
	}

	public String getOrganization() {
		return organization;
	}

	public void setOrganization(String organization) {
		this.organization = organization;
	}

	public String getBranchFrom() {
		return branchFrom;
	}

	public void setBranchFrom(String branchFrom) {
		this.branchFrom = branchFrom;
	}

	public String getBranchTo() {
		return branchTo;
	}

	public void setBranchTo(String branchTo) {
		this.branchTo = branchTo;
	}

	

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}
	 public String getSiteId() { return siteId; }
    public void setSiteId(String siteId) { this.siteId = siteId; }

    public List<String> getAssetIds() { return assetIds; }
    public void setAssetIds(List<String> assetIds) { this.assetIds = assetIds; }
	public List<String> getAssetList() { return assetList; }
    public void setAssetList(List<String> assetList) { this.assetList = assetList; }

}
