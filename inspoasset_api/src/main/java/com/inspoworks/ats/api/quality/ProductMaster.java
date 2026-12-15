package com.inspoworks.ats.api.quality;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_products")
public class ProductMaster {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_code")
    private String productCode;

    @Column(name = "product_name")
    private String productName;
    
    

public ProductMaster() {
		super();
	}

public ProductMaster(Long id, String productCode, String productName) {
		super();
		this.id = id;
		this.productCode = productCode;
		this.productName = productName;
	}

public ProductMaster(String productCode, String productName) {
	super();
	this.productCode = productCode;
	this.productName = productName;
}

//    @Column(name = "description", length = 1000)
//    private String description;
//
//    @Column(name = "category", length = 100)
//    private String category;
//
//    @Column(name = "uom", length = 20)
//    private String uom;

//    @Column(name = "standard_price", precision = 15, scale = 2)
//    private BigDecimal standardPrice;

//    @Column(name = "status", length = 20)
//    private String status;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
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

//	public String getDescription() {
//		return description;
//	}
//
//	public void setDescription(String description) {
//		this.description = description;
//	}
//
//	public String getCategory() {
//		return category;
//	}
//
//	public void setCategory(String category) {
//		this.category = category;
//	}
//
//	public String getUom() {
//		return uom;
//	}
//
//	public void setUom(String uom) {
//		this.uom = uom;
//	}
//
////	public BigDecimal getStandardPrice() {
////		return standardPrice;
////	}
////
////	public void setStandardPrice(BigDecimal standardPrice) {
////		this.standardPrice = standardPrice;
////	}
//
//	public String getStatus() {
//		return status;
//	}
//
//	public void setStatus(String status) {
//		this.status = status;
//	}

 
}
