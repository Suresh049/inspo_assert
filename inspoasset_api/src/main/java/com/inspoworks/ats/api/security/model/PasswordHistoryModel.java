package com.inspoworks.ats.api.security.model;

import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;

import java.util.Objects;

@Entity
@Table(name  ="tbl_password_history") 
public class PasswordHistoryModel extends BaseModel {
	private static final long serialVersionUID = 1905122041950251207L;


	@Id
	private String passwordHistoryId;
	
	@Column(name = "usr_id")
	private String userId; 
	
	@OneToOne(cascade = CascadeType.ALL)
	@JoinColumn(name = "user_id")
    protected User passwordHistoryModeluser; 
	
	@Embedded
	@ElementCollection
	private List<PasswordDetails> passwordDetail;

	public PasswordHistoryModel() {
	}

	public PasswordHistoryModel(String userId, List<PasswordDetails> passwordDetail) {
		super();
		this.userId = userId;
		this.passwordDetail = passwordDetail;
	}

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public List<PasswordDetails> getPasswordDetail() {
		return passwordDetail;
	}

	public void setPasswordDetail(List<PasswordDetails> passwordDetail) {
		this.passwordDetail = passwordDetail;
	}

	public String getPasswordHistoryId() {
		return passwordHistoryId;
	}

	public void setPasswordHistoryId(String passwordHistoryId) {
		this.passwordHistoryId = passwordHistoryId;
	}

	public User getPasswordHistoryModeluser() {
		return passwordHistoryModeluser;
	}

	public void setPasswordHistoryModeluser(User passwordHistoryModeluser) {
		this.passwordHistoryModeluser = passwordHistoryModeluser;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		PasswordHistoryModel that = (PasswordHistoryModel) o;
		return Objects.equals(passwordHistoryId, that.passwordHistoryId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(passwordHistoryId);
	}

	@Override
	public String toString() {
		return "PasswordHistoryModel{" +
				"passwordHistoryId='" + passwordHistoryId + '\'' +
				", userId='" + userId + '\'' +
				'}';
	}
	
	

}
