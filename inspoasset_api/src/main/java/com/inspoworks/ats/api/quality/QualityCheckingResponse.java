package com.inspoworks.ats.api.quality;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.masters.model.InspectionImage;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;

@Entity
@Table(name = "tbl_quality_checking_response")
public class QualityCheckingResponse extends BaseModel{


	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;
	
	@Column(name = "inspection_id")
	private Integer inspectionId;
	
	@Column(name = "gate_pass_no")
	private String gatePassNo;
	
	@Column(name = "posting_date")
	@Temporal(TemporalType.TIMESTAMP)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
	private Date postingDate;
	
	
	@Column(name = "document_date")
	@Temporal(TemporalType.TIMESTAMP)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private Date documentDate;
	
	
	@Column(name = "document_type")
	private String documentType;   //grn,production,customer_return
	
	@Column(name = "document_number")
	private String documentNumber;
	
	
	// @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	// @JoinColumn(name = "gate_pass_no")  
	// private List<QcGatePassReading> qcReadings = new ArrayList<>();

//	 @Column(name = "product_code", length = 50)
//    private String productCode;

	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "quality_checking_response_id")
    private List<QcGatePassReading> checkpoints = new ArrayList<>();
   
    @Column(name = "gr_number")
    private String grNumber;
    
    @Column(name = "total_accepted_qty")
    private String totalAcceptedQty;

    @Column(name = "total_rejected_qty")
    private String totalRejectedQty;
    @Column(name = "total_quarantine_qty")
    private String totalQuarantineQty;
	// @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	// @JoinColumn(name = "inspection_id")  
	// private List<InspectionImage> attachementFile = new ArrayList<>();
	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
@JoinColumn(name = "quality_checking_response_id")  
private List<InspectionImage> attachementFile = new ArrayList<>();
	
	@Transient
	private List<InventoryTrackingDetail> inventoryTrackingDetails =new ArrayList<>();
	
	@Transient
	private String cardName;
	
	@Transient
	private Integer docNum;

    public List<InspectionImage> getAttachementFile() {
		return attachementFile;
	}

	public void setAttachementFile(List<InspectionImage> attachementFile) {
		this.attachementFile = attachementFile;
	}

	public String getGrNumber() {
        return grNumber;
    }

    public void setGrNumber(String grNumber) {
        this.grNumber = grNumber;
    }

	public List<QcGatePassReading> getCheckpoints() { return checkpoints; }
    public void setCheckpoints(List<QcGatePassReading> checkpoints) { this.checkpoints = checkpoints; }
//	public String getProductCode() {
//		return productCode;
//	}
//
//	 public void setProductCode(String productCode) {
//		 this.productCode = productCode;
//	 }


	public Integer getId() {
		return id;
	}


	public void setId(Integer id) {
		this.id = id;
	}


	public Integer getInspectionId() {
		return inspectionId;
	}


	public void setInspectionId(Integer inspectionId) {
		this.inspectionId = inspectionId;
	}


	public String getGatePassNo() {
		return gatePassNo;
	}


	public void setGatePassNo(String gatePassNo) {
		this.gatePassNo = gatePassNo;
	}


	public Date getPostingDate() {
		return postingDate;
	}


	public void setPostingDate(Date postingDate) {
		this.postingDate = postingDate;
	}


	public Date getDocumentDate() {
		return documentDate;
	}


	public void setDocumentDate(Date documentDate) {
		this.documentDate = documentDate;
	}


	public String getDocumentType() {
		return documentType;
	}


	public void setDocumentType(String documentType) {
		this.documentType = documentType;
	}


	public String getDocumentNumber() {
		return documentNumber;
	}


	public void setDocumentNumber(String documentNumber) {
		this.documentNumber = documentNumber;
	}

	public List<InventoryTrackingDetail> getInventoryTrackingDetails() {
		return inventoryTrackingDetails;
	}

	public void setInventoryTrackingDetails(List<InventoryTrackingDetail> inventoryTrackingDetails) {
		this.inventoryTrackingDetails = inventoryTrackingDetails;
	}

	public String getCardName() {
		return cardName;
	}

	public void setCardName(String cardName) {
		this.cardName = cardName;
	}

	public String getTotalAcceptedQty() {
		return totalAcceptedQty;
	}

	public void setTotalAcceptedQty(String totalAcceptedQty) {
		this.totalAcceptedQty = totalAcceptedQty;
	}

	public String getTotalRejectedQty() {
		return totalRejectedQty;
	}

	public void setTotalRejectedQty(String totalRejectedQty) {
		this.totalRejectedQty = totalRejectedQty;
	}

	public String getTotalQuarantineQty() {
		return totalQuarantineQty;
	}

	public void setTotalQuarantineQty(String totalQuarantineQty) {
		this.totalQuarantineQty = totalQuarantineQty;
	}

	public Integer getDocNum() {
		return docNum;
	}

	public void setDocNum(Integer docNum) {
		this.docNum = docNum;
	}


	// public List<QcGatePassReading> getQcReadings() {
	// 	return qcReadings;
	// }


	// public void setQcReadings(List<QcGatePassReading> qcReadings) {
	// 	this.qcReadings = qcReadings;
	// }


	

}
