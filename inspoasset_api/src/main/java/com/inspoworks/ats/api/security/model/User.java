package com.inspoworks.ats.api.security.model;

import java.util.Objects;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_user")
public class User extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = Constants.USERID)
	protected String userId;

	@Column(name = Constants.FIRSTNAME)
	protected String firstName;

	@Column(name = Constants.LASTNAME)
	protected String lastName;

	@Column(name = Constants.EMAIL)
	protected String email;

	@Column(name = Constants.PHONENO)
	protected String phoneNo;

	@Column(name = Constants.ROLEID)
	protected String roleId;

	@Column(name = Constants.ROLENAME)
	protected String roleName;

	@Column(name = Constants.ONLINE)
	private boolean online;

	@Column(name = Constants.STATUS)
	protected String status;

	@Column(name = Constants.IMAGEURL)
	private String imageUrl;

	@Column(name = Constants.NEWUSERVALIDATEWEB)
	protected Boolean newUserValidateWeb;

	@Column(name = Constants.NEWUSERVALIDATEMOBILE)
	protected Boolean newUserValidateMobile;

	@Column(name = Constants.MOBILECHANNEL)
	protected Boolean mobileChannel;

	@Column(name = Constants.WEBCHANNEL)
	protected Boolean webChannel;

	@Column(name = Constants.ISUSERONBOARDED)
	protected Boolean isUserOnboarded;

	@Column(name = Constants.OTPVERIFIED)
	protected Boolean otpVerified;

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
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

	public String getPhoneNo() {
		return phoneNo;
	}

	public void setPhoneNo(String phoneNo) {
		this.phoneNo = phoneNo;
	}

	public String getRoleId() {
		return roleId;
	}

	public void setRoleId(String roleId) {
		this.roleId = roleId;
	}

	public String getRoleName() {
		return roleName;
	}

	public void setRoleName(String roleName) {
		this.roleName = roleName;
	}

	public boolean isOnline() {
		return online;
	}

	public void setOnline(boolean online) {
		this.online = online;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public void setImageUrl(String imageUrl) {
		this.imageUrl = imageUrl;
	}

	public Boolean getNewUserValidateWeb() {
		return newUserValidateWeb;
	}

	public void setNewUserValidateWeb(Boolean newUserValidateWeb) {
		this.newUserValidateWeb = newUserValidateWeb;
	}

	public Boolean getNewUserValidateMobile() {
		return newUserValidateMobile;
	}

	public void setNewUserValidateMobile(Boolean newUserValidateMobile) {
		this.newUserValidateMobile = newUserValidateMobile;
	}

	public Boolean getMobileChannel() {
		return mobileChannel;
	}

	public void setMobileChannel(Boolean mobileChannel) {
		this.mobileChannel = mobileChannel;
	}

	public Boolean getWebChannel() {
		return webChannel;
	}

	public void setWebChannel(Boolean webChannel) {
		this.webChannel = webChannel;
	}

	public Boolean getIsUserOnboarded() {
		return isUserOnboarded;
	}

	public void setIsUserOnboarded(Boolean isUserOnboarded) {
		this.isUserOnboarded = isUserOnboarded;
	}

	public Boolean getOtpVerified() {
		return otpVerified;
	}

	public void setOtpVerified(Boolean otpVerified) {
		this.otpVerified = otpVerified;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o)
			return true;
		if (o == null || getClass() != o.getClass())
			return false;
		User user = (User) o;
		return Objects.equals(userId, user.userId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(userId);
	}
}
