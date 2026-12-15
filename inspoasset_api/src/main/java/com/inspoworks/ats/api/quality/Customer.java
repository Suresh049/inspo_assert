package com.inspoworks.ats.api.quality;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_customers")
public class Customer extends BaseModel{
	    /**
	 * 
	 */
	private static final long serialVersionUID = 1L;

		@Id
	    @GeneratedValue(strategy = GenerationType.IDENTITY)
	    private Long id;
		
		 @Column(nullable = false, length = 100)
		 private String cardCode;
		 
		 @Column(nullable = false, length = 200)
		 private String cardName;

		public Long getId() {
			return id;
		}

		public void setId(Long id) {
			this.id = id;
		}

		public String getCardCode() {
			return cardCode;
		}

		public void setCardCode(String cardCode) {
			this.cardCode = cardCode;
		}

		public String getCardName() {
			return cardName;
		}

		public void setCardName(String cardName) {
			this.cardName = cardName;
		}

	

//	    @Column(nullable = false, length = 100)
//	    private String firstName;
//
//	    @Column(nullable = false, length = 100)
//	    private String lastName;
//
//	    @Column(nullable = false, unique = true, length = 150)
//	    private String email;
//
//	    @Column(length = 20)
//	    private String phone;
//
//	    @Column(length = 255)
//	    private String address;
//
//	    @Column(length = 100)
//	    private String city;
//
//	    @Column(length = 100)
//	    private String state;
//
//	    @Column(length = 20)
//	    private String pinCode;
//
//	    @Column(length = 100)
//	    private String country;
//
//	    @Enumerated(EnumType.STRING)
//	    @Column(nullable = false)
//	    private CustomerStatus status;
	    
//	    public enum CustomerStatus {
//	        ACTIVE, INACTIVE, BLOCKED
//	    }
//
//		public Long getId() {
//			return id;
//		}
//
//		public void setId(Long id) {
//			this.id = id;
//		}
//
//		public String getFirstName() {
//			return firstName;
//		}
//
//		public void setFirstName(String firstName) {
//			this.firstName = firstName;
//		}
//
//		public String getLastName() {
//			return lastName;
//		}
//
//		public void setLastName(String lastName) {
//			this.lastName = lastName;
//		}
//
//		public String getEmail() {
//			return email;
//		}
//
//		public void setEmail(String email) {
//			this.email = email;
//		}
//
//		public String getPhone() {
//			return phone;
//		}
//
//		public void setPhone(String phone) {
//			this.phone = phone;
//		}
//
//		public String getAddress() {
//			return address;
//		}
//
//		public void setAddress(String address) {
//			this.address = address;
//		}
//
//		public String getCity() {
//			return city;
//		}
//
//		public void setCity(String city) {
//			this.city = city;
//		}
//
//		public String getState() {
//			return state;
//		}
//
//		public void setState(String state) {
//			this.state = state;
//		}
//
//		public String getPinCode() {
//			return pinCode;
//		}
//
//		public void setPinCode(String pinCode) {
//			this.pinCode = pinCode;
//		}
//
//		public String getCountry() {
//			return country;
//		}
//
//		public void setCountry(String country) {
//			this.country = country;
//		}
//
//		public CustomerStatus getStatus() {
//			return status;
//		}
//
//		public void setStatus(CustomerStatus status) {
//			this.status = status;
//		}
	    
	    

}
