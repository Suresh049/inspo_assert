package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "tbl_bidder")
public class Bidder extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "bidderId")
	private String bidderId;

	@Column(name = "bidderNumber")
	private String bidderNumber;

	@Column(name = "firstName")
	private String firstName;

	@Column(name = "lastName")
	private String lastName;

	@Column(name = "email")
	private String email;

	@Column(name = "phone")
	private String phone;

	@Column(name = "address", length = 1000)
	private String address;

	@Column(name = "registrationDate")
	private LocalDate registrationDate;

	@Column(name = "status")
	private String status; // ACTIVE, SUSPENDED, BLACKLISTED

	@Column(name = "complianceStatus")
	private String complianceStatus; // COMPLIANT, NON_COMPLIANT, PENDING

	@Column(name = "notes", length = 2000)
	private String notes;

	public Bidder() {
		super();
	}

	public Bidder(String bidderId, String bidderNumber, String firstName, String lastName, String email, String phone,
			String address, LocalDate registrationDate, String status, String complianceStatus, String notes) {
		super();
		this.bidderId = bidderId;
		this.bidderNumber = bidderNumber;
		this.firstName = firstName;
		this.lastName = lastName;
		this.email = email;
		this.phone = phone;
		this.address = address;
		this.registrationDate = registrationDate;
		this.status = status;
		this.complianceStatus = complianceStatus;
		this.notes = notes;
	}

	public String getBidderId() {
		return bidderId;
	}

	public void setBidderId(String bidderId) {
		this.bidderId = bidderId;
	}

	public String getBidderNumber() {
		return bidderNumber;
	}

	public void setBidderNumber(String bidderNumber) {
		this.bidderNumber = bidderNumber;
	}

	public String getFirstName() {
		return firstName;
	}

	public void setFirstName(String firstName) {
		this.firstName = firstName;
	}

	public String getLastName() {
		return lastName;
	}

	public void setLastName(String lastName) {
		this.lastName = lastName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public LocalDate getRegistrationDate() {
		return registrationDate;
	}

	public void setRegistrationDate(LocalDate registrationDate) {
		this.registrationDate = registrationDate;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getComplianceStatus() {
		return complianceStatus;
	}

	public void setComplianceStatus(String complianceStatus) {
		this.complianceStatus = complianceStatus;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

}
