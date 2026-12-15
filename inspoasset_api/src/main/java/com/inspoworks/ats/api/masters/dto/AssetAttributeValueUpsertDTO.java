package com.inspoworks.ats.api.masters.dto;

/**
 * Request item for PUT asset/{assetId}/attributes.
 */
public class AssetAttributeValueUpsertDTO {

    private String attributeDefinitionId;
    private Object value; // String, Number, Date, Boolean

    public String getAttributeDefinitionId() {
        return attributeDefinitionId;
    }

    public void setAttributeDefinitionId(String attributeDefinitionId) {
        this.attributeDefinitionId = attributeDefinitionId;
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Object value) {
        this.value = value;
    }
}
