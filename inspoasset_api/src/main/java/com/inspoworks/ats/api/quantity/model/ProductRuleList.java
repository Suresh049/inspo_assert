package com.inspoworks.ats.api.quantity.model;

public class ProductRuleList {

	private Integer id;
	private String productCode;
	private String productName;
	private Long checkPointSize;
	
	
	
	public ProductRuleList(String productCode, String productName, Long checkPointSize) {
		super();
		this.productCode = productCode;
		this.productName = productName;
		this.checkPointSize = checkPointSize;
	}
	public ProductRuleList(Integer id, String productCode, String productName, Long checkPointSize) {
		super();
		this.id = id;
		this.productCode = productCode;
		this.productName = productName;
		this.checkPointSize = checkPointSize;
	}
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
	public String getProductName() {
		return productName;
	}
	public void setProductName(String productName) {
		this.productName = productName;
	}
	public Long getCheckPointSize() {
		return checkPointSize;
	}
	public void setCheckPointSize(Long checkPointSize) {
		this.checkPointSize = checkPointSize;
	}
	
	
	
}
