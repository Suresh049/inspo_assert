package com.inspoworks.ats.api.quality;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_qc_inventory_tracking")
public class InventoryTrackingDetail {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	private Integer qualityCheckingId;
	
    private String itemCode;

    private String itemDescription;

    private String trackingNumber; // Batch No / Serial No

    private BigDecimal quantity;

    private String trackingType; // BATCH / SERIAL

    private Integer baseType;

    private Integer baseEntry;
    
    private String acceptedQty;
    
    private String rejectedQty;
    
    private String quarantineQty;

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public Integer getQualityCheckingId() {
		return qualityCheckingId;
	}

	public void setQualityCheckingId(Integer qualityCheckingId) {
		this.qualityCheckingId = qualityCheckingId;
	}

	public String getItemCode() {
		return itemCode;
	}

	public void setItemCode(String itemCode) {
		this.itemCode = itemCode;
	}

	public String getItemDescription() {
		return itemDescription;
	}

	public void setItemDescription(String itemDescription) {
		this.itemDescription = itemDescription;
	}

	public String getTrackingNumber() {
		return trackingNumber;
	}

	public void setTrackingNumber(String trackingNumber) {
		this.trackingNumber = trackingNumber;
	}

	public BigDecimal getQuantity() {
		return quantity;
	}

	public void setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
	}

	public String getTrackingType() {
		return trackingType;
	}

	public void setTrackingType(String trackingType) {
		this.trackingType = trackingType;
	}

	public Integer getBaseType() {
		return baseType;
	}

	public void setBaseType(Integer baseType) {
		this.baseType = baseType;
	}

	public Integer getBaseEntry() {
		return baseEntry;
	}

	public void setBaseEntry(Integer baseEntry) {
		this.baseEntry = baseEntry;
	}

	public String getAcceptedQty() {
		return acceptedQty;
	}

	public void setAcceptedQty(String acceptedQty) {
		this.acceptedQty = acceptedQty;
	}

	public String getRejectedQty() {
		return rejectedQty;
	}

	public void setRejectedQty(String rejectedQty) {
		this.rejectedQty = rejectedQty;
	}

	public String getQuarantineQty() {
		return quarantineQty;
	}

	public void setQuarantineQty(String quarantineQty) {
		this.quarantineQty = quarantineQty;
	}

	
}
