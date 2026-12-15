package com.inspoworks.ats.api.security.model;

import java.time.LocalDateTime;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.util.CommonUtil;

@Entity
@Table(name  ="tbl_password_reset_token")
public class PasswordResetToken {

	private static final int EXPIRATION = 60 * 24;

	@Id
	@Column(name = Constants.ID)
	private Long id;

	@Column(name =Constants.TOKEN)
	private String token;

 	@OneToOne
	@JoinColumn(name = "user_auth_id")
	private UserAuth userAuth;

	@Column(name = Constants.EXPIRYDATE)
	private LocalDateTime expiryDate;

	public PasswordResetToken() {
		super();
	}
	public PasswordResetToken(final String token) {
		super();

		this.token = token;
		this.expiryDate = calculateExpiryDate(EXPIRATION);
	}

	public PasswordResetToken(final String token, final UserAuth user) {
		super();

		this.token = token;
		this.userAuth = user;
		this.expiryDate = calculateExpiryDate(EXPIRATION);
		this.id = System.currentTimeMillis();
	}
 

	private LocalDateTime calculateExpiryDate(final int expiryTimeInMinutes) {
		LocalDateTime dateTime =CommonUtil.getLocalDateTime();
		return	dateTime.plusDays(expiryTimeInMinutes);
	}

	public void updateToken(final String token) {
		this.token = token;
		this.expiryDate = calculateExpiryDate(EXPIRATION);
	}

	//

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((getExpiryDate() == null) ? 0 : getExpiryDate().hashCode());
		result = prime * result + ((getToken() == null) ? 0 : getToken().hashCode());
		result = prime * result + ((getUserAuth() == null) ? 0 : getUserAuth().hashCode());
		return result;
	}

	@Override
	public boolean equals(final Object obj) {
		if (this == obj) {
			return true;
		}
		if (obj == null) {
			return false;
		}
		if (getClass() != obj.getClass()) {
			return false;
		}
		final PasswordResetToken other = (PasswordResetToken) obj;
		if (getExpiryDate() == null) {
			if (other.getExpiryDate() != null) {
				return false;
			}
		} else if (!getExpiryDate().equals(other.getExpiryDate())) {
			return false;
		}
		if (getToken() == null) {
			if (other.getToken() != null) {
				return false;
			}
		} else if (!getToken().equals(other.getToken())) {
			return false;
		}
		if (getUserAuth() == null) {
			if (other.getUserAuth() != null) {
				return false;
			}
		} else if (!getUserAuth().equals(other.getUserAuth())) {
			return false;
		}
		return true;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getToken() {
		return token;
	}

	public void setToken(String token) {
		this.token = token;
	}

	public UserAuth getUserAuth() {
		return userAuth;
	}

	public void setUserAuth(UserAuth userAuth) {
		this.userAuth = userAuth;
	}

	public LocalDateTime getExpiryDate() {
		return expiryDate;
	}

	public void setExpiryDate(LocalDateTime expiryDate) {
		this.expiryDate = expiryDate;
	}

	public static int getExpiration() {
		return EXPIRATION;
	}

	@Override
	public String toString() {
		return "PasswordResetToken{" +
				"id=" + id +
				", token='" + token + '\'' +
				", expiryDate=" + expiryDate +
				'}';
	}
 

}
