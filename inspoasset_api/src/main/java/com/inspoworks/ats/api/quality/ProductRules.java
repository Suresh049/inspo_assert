package com.inspoworks.ats.api.quality;

import java.math.BigDecimal;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "tbl_product_rules")
public class ProductRules extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(name = "product_code")
	private String productCode;

	@Column(name = "check_point")
	private String checkPoint;

	@Column(name = "inspection_type")
	private String inspectionType; // numeric ,visual

	@Column(name = "status")
	private String status;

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
	 * Unit of measurement — e.g. PH, mm, DPI
	 */
	@Column(name = "unit", length = 20)
	private String unit;

	@Column(name = "remark", columnDefinition = "TEXT")
	private String remark;

	@Transient
	private BigDecimal reading;

	@Transient
	private String verdict;

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getProductCode() {
		return productCode;
	}

	public void setProductCode(String productCode) {
		this.productCode = productCode;
	}

	public String getCheckPoint() {
		return checkPoint;
	}

	public void setCheckPoint(String checkPoint) {
		this.checkPoint = checkPoint;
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

	public String getUnit() {
		return unit;
	}

	public void setUnit(String unit) {
		this.unit = unit;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getRemark() {
		return remark;
	}

	public void setRemark(String remark) {
		this.remark = remark;
	}

	public BigDecimal getReading() {
		return reading;
	}

	public void setReading(BigDecimal reading) {
		this.reading = reading;
	}

	public String getVerdict() {
		return verdict;
	}

	public void setVerdict(String verdict) {
		this.verdict = verdict;
	}

}
