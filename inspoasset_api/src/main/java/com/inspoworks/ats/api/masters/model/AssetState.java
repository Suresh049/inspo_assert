package com.inspoworks.ats.api.masters.model;

 import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;


@Entity
@Table(name  = "tbl_asset_state")
public class AssetState extends BaseModel{
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	private String assetStateId;
	
	@Column(name = Constants.ASSETSTATE)
	private String assetState;
	
	@Column(length = 600)
	private String assetStateDescription;
	@Column(name = "status")
private String status;

public String getStatus() {
    return status;
}

public void setStatus(String status) {
    this.status = status;
}

	public String getAssetStateId() {
		return assetStateId;
	}

	public void setAssetStateId(String assetStateId) {
		this.assetStateId = assetStateId;
	}

	public String getAssetState() {
		return assetState;
	}

	public void setAssetState(String assetState) {
		this.assetState = assetState;
	}

	public String getAssetStateDescription() {
		return assetStateDescription;
	}

	public void setAssetStateDescription(String assetStateDescription) {
		this.assetStateDescription = assetStateDescription;
	}
	



	
	

}
