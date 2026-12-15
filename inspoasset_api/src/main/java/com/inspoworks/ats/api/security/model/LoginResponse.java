package com.inspoworks.ats.api.security.model;

public class LoginResponse {

	
	private String token;
	// private String refreshToken;
	private User user;
	private Role role;
	private String language;
	
	
	
	
	
	public String getLanguage() {
		return language;
	}

	public void setLanguage(String language) {
		this.language = language;
	}

	public String getToken() {
		return token;
	}

	public void setToken(String token) {
		this.token = token;
	}

	// public String getRefreshToken() {
	// 	return refreshToken;
	// }

	// public void setRefreshToken(String refreshToken) {
	// 	this.refreshToken = refreshToken;
	// }

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public Role getRole() {
		return role;
	}

	public void setRole(Role role) {
		this.role = role;
	}

}
