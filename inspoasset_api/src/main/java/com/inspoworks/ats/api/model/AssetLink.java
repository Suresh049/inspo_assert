package com.inspoworks.ats.api.model;

import java.util.Date;
import jakarta.persistence.*;
import com.inspoworks.ats.api.base.model.BaseModel;

@Entity
@Table(name = "tbl_asset_link")
public class AssetLink extends BaseModel {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "link_id")
    private String linkId;

    @Column(name = "asset_id", nullable = false)
    private String assetId;

    @Column(name = "linked_asset_id", nullable = false)
    private String linkedAssetId;



    public String getLinkId() { return linkId; }
    public void setLinkId(String linkId) { this.linkId = linkId; }

    public String getAssetId() { return assetId; }
    public void setAssetId(String assetId) { this.assetId = assetId; }

    public String getLinkedAssetId() { return linkedAssetId; }
    public void setLinkedAssetId(String linkedAssetId) { this.linkedAssetId = linkedAssetId; }

}