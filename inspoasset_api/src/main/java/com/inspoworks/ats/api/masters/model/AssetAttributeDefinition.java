package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_asset_attribute_definition")
@AttributeOverrides({
    @AttributeOverride(name = "createdOn", column = @Column(name = "created_on")),
    @AttributeOverride(name = "modifiedOn", column = @Column(name = "modified_on")),
    @AttributeOverride(name = "createdBy", column = @Column(name = "created_by")),
    @AttributeOverride(name = "modifiedBy", column = @Column(name = "modified_by")),
    @AttributeOverride(name = "versionNo", column = @Column(name = "version_no"))
})
public class AssetAttributeDefinition extends BaseModel {

    private static final long serialVersionUID = 1L;

    public static final String DATA_TYPE_TEXT = "TEXT";
    public static final String DATA_TYPE_NUMBER = "NUMBER";
    public static final String DATA_TYPE_DATE = "DATE";
    public static final String DATA_TYPE_BOOLEAN = "BOOLEAN";
    public static final String DATA_TYPE_LIST = "LIST";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_DEPRECATED = "DEPRECATED";

    @Id
    @Column(name = "attribute_definition_id")
    private String attributeDefinitionId;

    @Column(name = "attribute_code", nullable = false, length = 100)
    private String attributeCode;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "data_type", nullable = false, length = 50)
    private String dataType;

    @Column(name = "unit", length = 50)
    private String unit;

    @Column(name = "allowed_values", columnDefinition = "TEXT")
    private String allowedValues;

    @Column(name = "category_id")
    private String categoryId;

    @Column(name = "is_required", nullable = false)
    private Boolean isRequired = false;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(name = "status", nullable = false, length = 50)
    private String status = STATUS_ACTIVE;

     @Column(name = "asset_type_id")
    private String assetTypeId;
     @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "asset_type_id", insertable = false, updatable = false)
    private AssetType assetType;  
@jakarta.persistence.Transient 
    private String categoryName;

     public String getCategoryName() { return categoryName; }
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
    public String getAttributeDefinitionId() {
        return attributeDefinitionId;
    }

    public void setAttributeDefinitionId(String attributeDefinitionId) {
        this.attributeDefinitionId = attributeDefinitionId;
    }

    public String getAttributeCode() {
        return attributeCode;
    }

    public void setAttributeCode(String attributeCode) {
        this.attributeCode = attributeCode;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getAllowedValues() {
        return allowedValues;
    }

    public void setAllowedValues(String allowedValues) {
        this.allowedValues = allowedValues;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public Boolean getIsRequired() {
        return isRequired;
    }

    public void setIsRequired(Boolean isRequired) {
        this.isRequired = isRequired;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
