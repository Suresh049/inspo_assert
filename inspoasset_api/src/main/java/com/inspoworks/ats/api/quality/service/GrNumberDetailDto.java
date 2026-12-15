package com.inspoworks.ats.api.quality.service;
import java.util.List;

import com.inspoworks.ats.api.quality.ProductRules;


public class GrNumberDetailDto {
   
    private String productCode;
    private String productName;
    private List<ProductRules> productRules;
	public String getProductCode() {
		return productCode;
	}
	public void setProductCode(String productCode) {
		this.productCode = productCode;
	}
	public List<ProductRules> getProductRules() {
		return productRules;
	}
	public void setProductRules(List<ProductRules> productRules) {
		this.productRules = productRules;
	}
	public String getProductName() {
		return productName;
	}
	public void setProductName(String productName) {
		this.productName = productName;
	}

   
}
