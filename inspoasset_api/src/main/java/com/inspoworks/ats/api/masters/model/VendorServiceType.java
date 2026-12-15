package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_vendor_service_type")
public class VendorServiceType extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "serviceTypeId")
	protected String serviceTypeId;

	@Column(name = "serviceType")
	protected String serviceType;

	@Column(name = Constants.DESCRIPTION , columnDefinition = "TEXT")
	protected String description;

	@Column(name = "status")
    private String status;
	
	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getServiceTypeId() {
		return serviceTypeId;
	}

	public void setServiceTypeId(String serviceTypeId) {
		this.serviceTypeId = serviceTypeId;
	}

	public String getServiceType() {
		return serviceType;
	}

	public void setServiceType(String serviceType) {
		this.serviceType = serviceType;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}
}
