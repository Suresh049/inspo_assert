package com.inspoworks.ats.api.quality;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_qc_grn_item")
public class GrnItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "item_code")
    private String itemCode;

    @Column(name = "description")
    private String description;

    @Column(name = "quantity")
    private BigDecimal quantity;

    @Column(name = "uom")
    private String uom;

    @Column(name = "item_group_code")
    private Integer itemGroupCode;

    @Column(name = "man_batch_num")
    private String manBtchNum;

    @Column(name = "man_serial_num")
    private String manSerNum;

	@Column(name = "quality_checking_id")
	private Integer qualityCheckingId;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getItemCode() {
		return itemCode;
	}

	public void setItemCode(String itemCode) {
		this.itemCode = itemCode;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public BigDecimal getQuantity() {
		return quantity;
	}

	public void setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
	}

	public String getUom() {
		return uom;
	}

	public void setUom(String uom) {
		this.uom = uom;
	}

	public Integer getItemGroupCode() {
		return itemGroupCode;
	}

	public void setItemGroupCode(Integer itemGroupCode) {
		this.itemGroupCode = itemGroupCode;
	}

	public String getManBtchNum() {
		return manBtchNum;
	}

	public void setManBtchNum(String manBtchNum) {
		this.manBtchNum = manBtchNum;
	}

	public String getManSerNum() {
		return manSerNum;
	}

	public void setManSerNum(String manSerNum) {
		this.manSerNum = manSerNum;
	}

	public Integer getQualityCheckingId() {
		return qualityCheckingId;
	}

	public void setQualityCheckingId(Integer qualityCheckingId) {
		this.qualityCheckingId = qualityCheckingId;
	}


	
}
