package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.annotation.Transient;

@Entity
@Table(name  ="tbl_vendor_service") 
public class VendorService extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "serviceId")
	protected String serviceId;

	@Column(name = "serviceName")
	protected String serviceName;

	@Column(name = "glAccount")
	protected String glAccount;

	@Column(name = "description",length = 600)
	protected String description;

	 @Column(name = "status")
    protected String status; 
	
	 @Column(name = "assetId")
    protected String assetId;

    @Column(name = "serviceTypeId")
    protected String serviceTypeId;

    @Column(name = "serviceExpiry")
    protected String serviceExpiry;

    @Column(name = "vendor")
    protected String vendor;

    @Column(name = "cost")
    protected Double cost;
		@Transient  
	private String serviceType;

	public String getServiceType() { return serviceType; }
	public void setServiceType(String serviceType) { this.serviceType = serviceType; }
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
	
	public String getServiceId() {
		return serviceId;
	}

	public void setServiceId(String serviceId) {
		this.serviceId = serviceId;
	}

	public String getServiceName() {
		return serviceName;
	}

	public void setServiceName(String serviceName) {
		this.serviceName = serviceName;
	}

	public String getGlAccount() {
		return glAccount;
	}

	public void setGlAccount(String glAccount) {
		this.glAccount = glAccount;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	 public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getServiceTypeId() { return serviceTypeId; }
    public void setServiceTypeId(String serviceTypeId) { this.serviceTypeId = serviceTypeId; }

    public String getServiceExpiry() { return serviceExpiry; }
    public void setServiceExpiry(String serviceExpiry) { this.serviceExpiry = serviceExpiry; }

    public String getVendor() { return vendor; }
    public void setVendor(String vendor) { this.vendor = vendor; }

    public Double getCost() { return cost; }
    public void setCost(Double cost) { this.cost = cost; }
}
