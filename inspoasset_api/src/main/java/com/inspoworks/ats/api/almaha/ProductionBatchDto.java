package com.inspoworks.ats.api.almaha;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Maps the SAP SQLQueries('QC_PROD_BATCH') response row (IBT1 batch rolls
 * against a production receipt DocEntry). Field names differ from BatchDto
 * (which backs the GRN xsjs batch lookup), so this is a distinct type.
 */
public class ProductionBatchDto {

    @JsonProperty("ItemCode")
    private String itemCode;

    @JsonProperty("ItemName")
    private String itemName;

    @JsonProperty("BatchNum")
    private String batchNum;

    @JsonProperty("Quantity")
    private Double quantity;

    public String getItemCode() { return itemCode; }
    public String getItemName() { return itemName; }
    public String getBatchNum() { return batchNum; }
    public Double getQuantity() { return quantity; }

    @Override
    public String toString() {
        return "ProductionBatchDto{itemCode='" + itemCode + "', itemName='" + itemName
                + "', batchNum='" + batchNum + "', quantity=" + quantity + "}";
    }
}
