//package com.inspoworks.ats.api.quality;
//
//
//import java.time.LocalDate;
//import java.util.List;
//
//import jakarta.persistence.CascadeType;
//import jakarta.persistence.Column;
//import jakarta.persistence.Entity;
//import jakarta.persistence.FetchType;
//import jakarta.persistence.GeneratedValue;
//import jakarta.persistence.GenerationType;
//import jakarta.persistence.Id;
//import jakarta.persistence.OneToMany;
//import jakarta.persistence.Table;
//
//
//
//@Entity
//@Table(name = "tbl_qc_gate_pass")
//public class QcGatePass {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    @Column(name = "id")
//    private Long id;
//
//    /**
//     * Gate Pass No — system-generated unique document number
//     */
//    @Column(name = "gate_pass_no", unique = true, length = 50)
//    private String gatePassNo;
//
//    /**
//     * Posting Date — the date the gate pass is posted
//     */
//    @Column(name = "posting_date")
//    private LocalDate postingDate;
//
//    /**
//     * Document Date — the date of the source document
//     */
//    @Column(name = "document_date")
//    private LocalDate documentDate;
//
//    /**
//     * Doc. Type — e.g. "P" (Purchase), "S" (Sales), etc.
//     */
//    @Column(name = "doc_type", length = 10)
//    private String docType;
//
//    /**
//     * Production Order number linked to this gate pass
//     */
//    @Column(name = "prod_order", length = 50)
//    private String prodOrder;
//
//    /**
//     * Item Code being inspected
//     */
//    @Column(name = "item_code", nullable = false, length = 50)
//    private String itemCode;
//
//    /**
//     * Batch / Serial number of the item
//     */
//    @Column(name = "batch_serial", length = 100)
//    private String batchSerial;
//
//    /**
//     * Inspector assigned to this gate pass
//     */
//    @Column(name = "inspector_id")
//    private Integer inspectorId;
//
//    /**
//     * Status of the gate pass — e.g. Draft, Submitted, Approved
//     */
//    @Column(name = "status", length = 30)
//    private String status;
//
//    /**
//     * Overall Verdict of the QC — e.g. Accepted, Rejected, On Hold
//     */
//    @Column(name = "verdict", length = 30)
//    private String verdict;
//
//    /**
//     * Vendor linked to the gate pass
//     */
//    @Column(name = "vendor_code", length = 50)
//    private String vendorCode;
//
//    /**
//     * Free-text remarks for the gate pass
//     */
//    @Column(name = "remarks", length = 1000)
//    private String remarks;
//
//    /**
//     * Readings detail lines — one gate pass has many checkpoint readings
//     */
//    @OneToMany(mappedBy = "qcGatePass", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
//    private List<QcGatePassReading> readings;
//
//	public Long getId() {
//		return id;
//	}
//
//	public void setId(Long id) {
//		this.id = id;
//	}
//
//	public String getGatePassNo() {
//		return gatePassNo;
//	}
//
//	public void setGatePassNo(String gatePassNo) {
//		this.gatePassNo = gatePassNo;
//	}
//
//	public LocalDate getPostingDate() {
//		return postingDate;
//	}
//
//	public void setPostingDate(LocalDate postingDate) {
//		this.postingDate = postingDate;
//	}
//
//	public LocalDate getDocumentDate() {
//		return documentDate;
//	}
//
//	public void setDocumentDate(LocalDate documentDate) {
//		this.documentDate = documentDate;
//	}
//
//	public String getDocType() {
//		return docType;
//	}
//
//	public void setDocType(String docType) {
//		this.docType = docType;
//	}
//
//	public String getProdOrder() {
//		return prodOrder;
//	}
//
//	public void setProdOrder(String prodOrder) {
//		this.prodOrder = prodOrder;
//	}
//
//	public String getItemCode() {
//		return itemCode;
//	}
//
//	public void setItemCode(String itemCode) {
//		this.itemCode = itemCode;
//	}
//
//	public String getBatchSerial() {
//		return batchSerial;
//	}
//
//	public void setBatchSerial(String batchSerial) {
//		this.batchSerial = batchSerial;
//	}
//
//	public Integer getInspectorId() {
//		return inspectorId;
//	}
//
//	public void setInspectorId(Integer inspectorId) {
//		this.inspectorId = inspectorId;
//	}
//
//	public String getStatus() {
//		return status;
//	}
//
//	public void setStatus(String status) {
//		this.status = status;
//	}
//
//	public String getVerdict() {
//		return verdict;
//	}
//
//	public void setVerdict(String verdict) {
//		this.verdict = verdict;
//	}
//
//	public String getVendorCode() {
//		return vendorCode;
//	}
//
//	public void setVendorCode(String vendorCode) {
//		this.vendorCode = vendorCode;
//	}
//
//	public String getRemarks() {
//		return remarks;
//	}
//
//	public void setRemarks(String remarks) {
//		this.remarks = remarks;
//	}
//
//	public List<QcGatePassReading> getReadings() {
//		return readings;
//	}
//
//	public void setReadings(List<QcGatePassReading> readings) {
//		this.readings = readings;
//	}
//    
//    
//}
