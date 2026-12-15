package com.inspoworks.ats.api.quality;


import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;


@Entity
@Table(name = "tbl_qc_gate_pass_reading")
public class QcGatePassReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "qc_check_id")
    private Integer qcCheckId;

    /**
     * Row sequence number (#)
     */
    @Column(name = "line_no", nullable = false)
    private Integer lineNo;

    /**
     * Checkpoint Code — e.g. CP001
     */
    @Column(name = "cp_code", nullable = false, length = 30)
    private String cpCode;

    /**
     * Checkpoint Name — e.g. PH Level, Thickness, Density
     */
    @Column(name = "cp_name", nullable = false, length = 100)
    private String cpName;

    /**
     * Inspection type — e.g. Numeric, Visual
     */
    @Column(name = "inspection_type", length = 30)
    private String inspectionType;

    /**
     * Floor — minimum acceptable value
     */
    @Column(name = "floor_value", precision = 10, scale = 3)
    private BigDecimal floorValue;

    /**
     * Standard — target / nominal value
     */
    @Column(name = "standard_value", precision = 10, scale = 3)
    private BigDecimal standardValue;

    /**
     * Ceiling — maximum acceptable value
     */
    @Column(name = "ceiling_value", precision = 10, scale = 3)
    private BigDecimal ceilingValue;

    /**
     * Actual reading recorded by the inspector
     */
    @Column(name = "reading", precision = 10, scale = 3)
    private BigDecimal reading;

    /**
     * Unit of measurement — e.g. PH, mm, DPI
     */
    @Column(name = "unit", length = 20)
    private String unit;

    /**
     * Line-level verdict — e.g. Pass, Fail
     */
    @Column(name = "verdict", length = 20)
    private String verdict;

    /**
     * Line-level remarks
     */
    @Column(name = "remarks", length = 500)
    private String remarks;

	 @Column(name = "product_code", nullable = false, length = 50)
    private String productCode;

	@Column(name = "quality_inspection_id")
	private Integer qualityInspectionId;

	public Integer getQualityInspectionId() { return qualityInspectionId; }
	public void setQualityInspectionId(Integer qualityInspectionId) { 
		this.qualityInspectionId = qualityInspectionId; 
	}
	public String getProductCode() {
		return productCode;
	}

	 public void setProductCode(String productCode) {
		 this.productCode = productCode;
	 }

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public Integer getQcCheckId() {
		return qcCheckId;
	}

	public void setQcCheckId(Integer qcCheckId) {
		this.qcCheckId = qcCheckId;
	}

	public Integer getLineNo() {
		return lineNo;
	}

	public void setLineNo(Integer lineNo) {
		this.lineNo = lineNo;
	}

	public String getCpCode() {
		return cpCode;
	}

	public void setCpCode(String cpCode) {
		this.cpCode = cpCode;
	}

	public String getCpName() {
		return cpName;
	}

	public void setCpName(String cpName) {
		this.cpName = cpName;
	}

	public String getInspectionType() {
		return inspectionType;
	}

	public void setInspectionType(String inspectionType) {
		this.inspectionType = inspectionType;
	}

	public BigDecimal getFloorValue() {
		return floorValue;
	}

	public void setFloorValue(BigDecimal floorValue) {
		this.floorValue = floorValue;
	}

	public BigDecimal getStandardValue() {
		return standardValue;
	}

	public void setStandardValue(BigDecimal standardValue) {
		this.standardValue = standardValue;
	}

	public BigDecimal getCeilingValue() {
		return ceilingValue;
	}

	public void setCeilingValue(BigDecimal ceilingValue) {
		this.ceilingValue = ceilingValue;
	}

	public BigDecimal getReading() {
		return reading;
	}

	public void setReading(BigDecimal reading) {
		this.reading = reading;
	}

	public String getUnit() {
		return unit;
	}

	public void setUnit(String unit) {
		this.unit = unit;
	}

	public String getVerdict() {
		return verdict;
	}

	public void setVerdict(String verdict) {
		this.verdict = verdict;
	}

	public String getRemarks() {
		return remarks;
	}

	public void setRemarks(String remarks) {
		this.remarks = remarks;
	}

	
    
}
