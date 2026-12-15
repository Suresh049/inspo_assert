package com.inspoworks.ats.api.quality.service;

import java.util.List;

public class QCSummaryResponse {

    private Long totalAcceptedQty;
    private Long totalRejectedQty;
    private Long totalQuarantineQty;
    private List<ItemSummaryDTO> itemSummary;
    private List<ItemCheckPointDTO> itemCheckPoint;

  
    public QCSummaryResponse(Long totalAcceptedQty, Long totalRejectedQty,
                              Long totalQuarantineQty,
                              List<ItemSummaryDTO> itemSummary,
                              List<ItemCheckPointDTO> itemCheckPoint) {
        this.totalAcceptedQty   = totalAcceptedQty;
        this.totalRejectedQty   = totalRejectedQty;
        this.totalQuarantineQty = totalQuarantineQty;
        this.itemSummary        = itemSummary;
        this.itemCheckPoint     = itemCheckPoint;
    }

 
    public Long getTotalAcceptedQty()   { return totalAcceptedQty; }
    public Long getTotalRejectedQty()   { return totalRejectedQty; }
    public Long getTotalQuarantineQty() { return totalQuarantineQty; }
    public List<ItemSummaryDTO> getItemSummary()       { return itemSummary; }
    public List<ItemCheckPointDTO> getItemCheckPoint() { return itemCheckPoint; }

   
    public static class ItemSummaryDTO {
        private String productCode;
        private String productName;
        private Long acceptedQty;
        private Long rejectedQty;
        private Long quarantineQty;

        public ItemSummaryDTO(String productCode, String productName,
                              Long acceptedQty, Long rejectedQty, Long quarantineQty) {
            this.productCode  = productCode;
            this.productName  = productName;
            this.acceptedQty  = acceptedQty;
            this.rejectedQty  = rejectedQty;
            this.quarantineQty = quarantineQty;
        }

        public String getProductCode()  { return productCode; }
        public String getProductName()  { return productName; }
        public Long getAcceptedQty()    { return acceptedQty; }
        public Long getRejectedQty()    { return rejectedQty; }
        public Long getQuarantineQty()  { return quarantineQty; }
    }

  
    public static class ItemCheckPointDTO {
        private String productCode;
        private String productName;
        private Long passCount;
        private Long failCount;

        public ItemCheckPointDTO(String productCode, String productName,
                                  Long passCount, Long failCount) {
            this.productCode = productCode;
            this.productName = productName;
            this.passCount   = passCount;
            this.failCount   = failCount;
        }

        public String getProductCode() { return productCode; }
        public String getProductName() { return productName; }
        public Long getPassCount()     { return passCount; }
        public Long getFailCount()     { return failCount; }
    }
}