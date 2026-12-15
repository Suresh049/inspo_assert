package com.inspoworks.ats.api.almaha;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Maps the SAP SQLQueries('QC_PROD_PROC') response row.
 * Unlike GrnDocumentDto, production receipts have no vendor (CardName) but
 * carry the originating Production Order number (ProductionNo).
 */
public class ProductionDocumentDto {

    @JsonProperty("ReceiptEntry")
    private Integer receiptEntry;

    @JsonProperty("ReceiptNo")
    private Integer receiptNo;

    @JsonProperty("ProductionNo")
    private String productionNo;

    @JsonProperty("DocDate")
    private String docDate;

    public Integer getReceiptEntry() { return receiptEntry; }
    public Integer getReceiptNo() { return receiptNo; }
    public String getProductionNo() { return productionNo; }
    public String getDocDate() { return docDate; }

    @Override
    public String toString() {
        return "ProductionDocumentDto{receiptEntry=" + receiptEntry + ", receiptNo=" + receiptNo
                + ", productionNo='" + productionNo + "', docDate='" + docDate + "'}";
    }
}
