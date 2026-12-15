package com.inspoworks.ats.api.security.model;

import java.util.Date;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

@Entity
@Table(name  ="tbl_user_auth")
public class UserAuth extends BaseModel {



	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
 

	@Id
	@Column(name = "user_auth_id", nullable = false)
	protected String userAuthId; 
	
	@Column(name = "usr_id")
	protected String userId;
	
	@Column(name=Constants.PASSWORD)
	protected String password;
	
	@Column(name=Constants.PASSCODE)
	protected String passcode;
	
	@Column(unique = true, nullable = false)
	protected String emailId;
	
	@Column(name=Constants.ENABLED)
	protected boolean authEnabled;
	
	@Column(name=Constants.PASSWORDEXPIRYDATE)
	protected Date passwordExpiryDate;
	
	@Column(name=Constants.CREDENTIALSEXPIRED) 
	protected boolean credentialsNonExpired;

	public String getUserAuthId() {
		return userAuthId;
	}

	public void setUserAuthId(String userAuthId) {
		this.userAuthId = userAuthId;
	}

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getPasscode() {
		return passcode;
	}

	public void setPasscode(String passcode) {
		this.passcode = passcode;
	}

	public String getEmailId() {
		return emailId;
	}

	public void setEmailId(String emailId) {
		this.emailId = emailId;
	}

	public boolean isAuthEnabled() {
		return authEnabled;
	}

	public void setAuthEnabled(boolean authEnabled) {
		this.authEnabled = authEnabled;
	}

	public Date getPasswordExpiryDate() {
		return passwordExpiryDate;
	}

	public void setPasswordExpiryDate(Date passwordExpiryDate) {
		this.passwordExpiryDate = passwordExpiryDate;
	}

	public boolean isCredentialsNonExpired() {
		return credentialsNonExpired;
	}

	public void setCredentialsNonExpired(boolean credentialsNonExpired) {
		this.credentialsNonExpired = credentialsNonExpired;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		UserAuth userAuth = (UserAuth) o;
		return Objects.equals(userAuthId, userAuth.userAuthId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(userAuthId);
	}

	@Override
	public String toString() {
		return "UserAuth{" +
				"userAuthId='" + userAuthId + '\'' +
				", userId='" + userId + '\'' +
				", emailId='" + emailId + '\'' +
				", authEnabled=" + authEnabled +
				'}';
	}
	
//	@OneToOne(mappedBy = "userAuth")
//	private PasswordResetToken passwordResetToken;
	
	
//	@OneToOne(cascade = CascadeType.ALL , fetch =  FetchType.LAZY)
//	@JoinColumn(
//			name = Constants.USER_ID , 
//			referencedColumnName = "userId"
//	)
//	protected User Authuser; 
//

	

	
}
