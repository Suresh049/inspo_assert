package com.inspoworks.ats.api.security.model;

import java.util.Set;

public class RoleDetail {

	protected String roleId;
	

	protected String roleName;
	

	protected String description;
	
	
	private Set<RoleServices> screens;
	
	private Set<String> roleService;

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

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Set<RoleServices> getScreens() {
		return screens;
	}

	public void setScreens(Set<RoleServices> screens) {
		this.screens = screens;
	}

	public Set<String> getRoleService() {
		return roleService;
	}

	public void setRoleService(Set<String> roleService) {
		this.roleService = roleService;
	}
	
	
	
	
	
	
	
	
	
}
