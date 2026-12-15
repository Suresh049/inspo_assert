package com.inspoworks.ats.api.quality;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_customer_delivery_items")
public class CustomerDeliveryItem extends BaseModel{

	/**
	 * 
	 */
	private static final long serialVersionUID = -6311528705704382385L;
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
	    private String description;
	    private String itemCode;
	    private Integer itemGroupCode;
	    private String manBtchNum;
	    private String manSerNum;
	    private Double quantity;
	    private String uom;
	    private String btchOrSerialNumber;
	    private Integer docEntry;
		public Long getId() {
			return id;
		}
		public void setId(Long id) {
			this.id = id;
		}
		public String getDescription() {
			return description;
		}
		public void setDescription(String description) {
			this.description = description;
		}
		public String getItemCode() {
			return itemCode;
		}
		public void setItemCode(String itemCode) {
			this.itemCode = itemCode;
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
		public Double getQuantity() {
			return quantity;
		}
		public void setQuantity(Double quantity) {
			this.quantity = quantity;
		}
		public String getUom() {
			return uom;
		}
		public void setUom(String uom) {
			this.uom = uom;
		}
		public String getBtchOrSerialNumber() {
			return btchOrSerialNumber;
		}
		public void setBtchOrSerialNumber(String btchOrSerialNumber) {
			this.btchOrSerialNumber = btchOrSerialNumber;
		}
		public Integer getDocEntry() {
			return docEntry;
		}
		public void setDocEntry(Integer docEntry) {
			this.docEntry = docEntry;
		}
	    
	    
}
