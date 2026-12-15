package com.inspoworks.ats.api.masters.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.inspoworks.ats.api.base.model.BaseModel;
@Entity
@Table(name = "tbl_vendor_service_type_mapping")
public class VendorServiceTypeMapping extends BaseModel {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    @Column(name = "asset_id")
    private String assetId;

    @Column(name = "service_type_id")
    private String serviceTypeId;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getServiceTypeId() { return serviceTypeId; }
    public void setServiceTypeId(String serviceTypeId) { this.serviceTypeId = serviceTypeId; }
}
