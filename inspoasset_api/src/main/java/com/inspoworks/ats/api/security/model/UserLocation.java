package com.inspoworks.ats.api.security.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.Table; 
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;

import com.inspoworks.ats.api.base.constant.Constants;

@Entity
@Embeddable
@Table(name  ="tbl_user_location")
public class UserLocation {

	@Id
	@Column(name = "userLocationId")
	private Long userLocationId;
	@Column(name =Constants.COUNTRY)
	private String country;
	@Column(name = Constants.ENABLED)
	private boolean enabled;

	@OneToOne( cascade =  CascadeType.ALL)
	@JoinColumn(name = "user_id")
	private User user;

	public UserLocation() {
		super();
		enabled = false;
	}

	public UserLocation(String country, User user) {
		super();
		this.country = country;
		this.user = user;
		enabled = false;
	}

	public Long getId() {
		return userLocationId;
	}

	public void setId(Long id) {
		this.userLocationId = id;
	}

	public String getCountry() {
		return country;
	}

	public void setCountry(String country) {
		this.country = country;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

}
