package com.inspoworks.ats.api.model;

import jakarta.persistence.*;
import com.inspoworks.ats.api.base.model.BaseModel;
import java.util.Date;

@Entity
@Table(name = "tbl_asset_service")
public class AssetService extends BaseModel {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "service_id")
    private String serviceId;

    @Column(name = "asset_id")
    private String assetId;

    @Column(name = "service_type_id")
    private String serviceTypeId;

    @Column(name = "service_date")
    private Date serviceDate;

    @Column(name = "status")
    private String status;


    @Column(name = "next_due_date")
    private Date nextDueDate;

    @Column(name = "active")
    private Boolean active;

    @Column(name = "frequency")
    private String frequency;  

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public String getServiceId() { return serviceId; }
    public void setServiceId(String serviceId) { this.serviceId = serviceId; }
    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }
    public String getServiceTypeId() { return serviceTypeId; }
    public void setServiceTypeId(String serviceTypeId) { this.serviceTypeId = serviceTypeId; }
    public Date getServiceDate() { return serviceDate; }
    public void setServiceDate(Date serviceDate) { this.serviceDate = serviceDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Date getNextDueDate() { return nextDueDate; }
    public void setNextDueDate(Date nextDueDate) { this.nextDueDate = nextDueDate; }
}