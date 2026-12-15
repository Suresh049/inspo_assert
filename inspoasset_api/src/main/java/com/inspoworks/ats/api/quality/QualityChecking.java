package com.inspoworks.ats.api.quality;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_quality_checking")
public class QualityChecking extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;


	/**
	 * GRN / Production / Customer Return
	 */
	@Column(name = "document_type", length = 30)
	private String documentType; // grn,production,customer_return

	@Column(name = "doc_entry", unique = true)
	private Integer docEntry;

	@Column(name = "doc_num")
	private Integer docNum;

	@Column(name = "card_name")
	private String cardName;

	@Column(name = "doc_date")
	private String docDate;

	/**
	 * Production Order number (SAP OIGN.IGN1.BaseRef) — only set for documentType="production".
	 */
	@Column(name = "production_no")
	private String productionNo;

	@Column(name = "warehouse_code")
	private String warehouseCode;

public QualityChecking() {
		super();
	}


public QualityChecking(Integer id, Integer docNum, String cardName) {
		super();
		this.id = id;
		this.docNum = docNum;
		this.cardName = cardName;
	}


//	@ElementCollection
//	@CollectionTable(
//	        name = "tbl_quality_items",
//	        joinColumns = @JoinColumn(name = "quality_checking_id")
//	)
//
//	private List<InventoryTrackingDetail> trackingDetails = new ArrayList<>();

//	@ElementCollection
//	@CollectionTable(
//	        name = "tbl_qc_grn_item",
//	        joinColumns = @JoinColumn(name = "quality_checking_id")
//	)
//	private List<GrnItem> grnItems = new ArrayList<>();

	public Integer getId() {
		return id;
	}


	public void setId(Integer id) {
		this.id = id;
	}


	public String getDocumentType() {
		return documentType;
	}


	public void setDocumentType(String documentType) {
		this.documentType = documentType;
	}


	public Integer getDocEntry() {
		return docEntry;
	}


	public void setDocEntry(Integer docEntry) {
		this.docEntry = docEntry;
	}


	public Integer getDocNum() {
		return docNum;
	}


	public void setDocNum(Integer docNum) {
		this.docNum = docNum;
	}


	public String getCardName() {
		return cardName;
	}


	public void setCardName(String cardName) {
		this.cardName = cardName;
	}


	public String getDocDate() {
		return docDate;
	}


	public void setDocDate(String docDate) {
		this.docDate = docDate;
	}


	public String getProductionNo() {
		return productionNo;
	}


	public void setProductionNo(String productionNo) {
		this.productionNo = productionNo;
	}


	public String getWarehouseCode() {
		return warehouseCode;
	}


	public void setWarehouseCode(String warehouseCode) {
		this.warehouseCode = warehouseCode;
	}


//	public List<InventoryTrackingDetail> getTrackingDetails() {
//		return trackingDetails;
//	}
//
//
//	public void setTrackingDetails(List<InventoryTrackingDetail> trackingDetails) {
//		this.trackingDetails = trackingDetails;
//	}


//	public List<GrnItem> getGrnItems() {
//		return grnItems;
//	}
//
//
//	public void setGrnItems(List<GrnItem> grnItems) {
//		this.grnItems = grnItems;
//	}
	
	
}