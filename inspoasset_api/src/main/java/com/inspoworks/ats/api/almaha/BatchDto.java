package com.inspoworks.ats.api.almaha;

import com.fasterxml.jackson.annotation.JsonProperty;

public class BatchDto {

    @JsonProperty("ItemCode")
    private String itemCode;

    @JsonProperty("Dscription")
    private String description;

    @JsonProperty("Batch")
    private String batch;

    @JsonProperty("Qty")
    private String qty;

    public String getItemCode() { return itemCode; }
    public String getDescription() { return description; }
    public String getBatch() { return batch; }
    public String getQty() { return qty; }

    @Override
    public String toString() {
        return "BatchDto{itemCode='" + itemCode + "', description='" + description
                + "', batch='" + batch + "', qty='" + qty + "'}";
    }
}
