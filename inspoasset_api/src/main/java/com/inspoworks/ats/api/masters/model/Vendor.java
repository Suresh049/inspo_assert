package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.model.Asset;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;


@Entity
@Table(name  ="tbl_vendor")
public class Vendor extends BaseModel{

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name ="vendorId")
	private String vendorId;
	
	@Column(name ="name")
	private String name;
	
	@Column(name ="contactPerson")
	private String contactPerson;
	
	@Column(name ="emailId")
	private String emailId;
	
	@Column(name ="contactNo")
	private String contactNo;
	
	@Column(name ="currency")
	private String currency;
	
	@Column(name ="description", columnDefinition = "TEXT")
	private String description;
	
	@Embedded
	@Column(name ="address")
	private Address address;
	
	@OneToOne(cascade = CascadeType.ALL)
	@JoinColumn(
			name = "asset_id" , 
			referencedColumnName = "assetId"
	)
	private Asset vendorAsset;
@Column(name = "status")
private String status;

public String getStatus() { return status; }
public void setStatus(String status) { this.status = status; }
	
	public String getVendorId() {
		return vendorId;
	}

	public void setVendorId(String vendorId) {
		this.vendorId = vendorId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getContactPerson() {
		return contactPerson;
	}

	@Override
	public String toString() {
		return "Vendor [vendorId=" + vendorId + ", name=" + name + ", contactPerson=" + contactPerson + ", emailId="
				+ emailId + ", contactNo=" + contactNo + ", currency=" + currency + ", description=" + description
				+ ", address=" + address + "]";
	}

	public void setContactPerson(String contactPerson) {
		this.contactPerson = contactPerson;
	}

	public String getEmailId() {
		return emailId;
	}

	public void setEmailId(String emailId) {
		this.emailId = emailId;
	}

	public String getContactNo() {
		return contactNo;
	}

	public void setContactNo(String contactNo) {
		this.contactNo = contactNo;
	}

	public String getCurrency() {
		return currency;
	}

	public void setCurrency(String currency) {
		this.currency = currency;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Address getAddress() {
		return address;
	}

	public void setAddress(Address address) {
		this.address = address;
	} 
	
	
}
