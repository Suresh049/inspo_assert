
package com.inspoworks.ats.api.security.model;

import java.util.List;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;

import java.util.Objects;

@Entity
@Table(name  ="tbl_role")
public class Role extends BaseModel{
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;


	@Id
	@Column(name=Constants.ROLEID)
	protected String roleId;
	
	@Column(name=Constants.ROLENAME)
	protected String roleName;
	
	@Column(name=Constants.DESCRIPTION, length = 600)
	protected String description;
	
	@OneToMany(cascade = CascadeType.ALL , fetch = FetchType.LAZY) 
	@JoinColumn(
			name = "role_screen_id"
	) 
	private List<RoleServices> screens;
	
	@Column(name = "roleService", length = 600)
	@ElementCollection
	private List<String> roleService;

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

	public List<RoleServices> getScreens() {
		return screens;
	}

	public void setScreens(List<RoleServices> screens) {
		this.screens = screens;
	}

	public List<String> getRoleService() {
		return roleService;
	}

	public void setRoleService(List<String> roleService) {
		this.roleService = roleService;
	}

	public Role() {
	}

	public Role(String roleId, String roleName, String description, List<RoleServices> screens, List<String> roleService) {
		this.roleId = roleId;
		this.roleName = roleName;
		this.description = description;
		this.screens = screens;
		this.roleService = roleService;
	}

	public static RoleBuilder builder() {
		return new RoleBuilder();
	}

	public static class RoleBuilder {
		private String roleId;
		private String roleName;
		private String description;
		private List<RoleServices> screens;
		private List<String> roleService;

		RoleBuilder() {
		}

		public RoleBuilder roleId(String roleId) {
			this.roleId = roleId;
			return this;
		}

		public RoleBuilder roleName(String roleName) {
			this.roleName = roleName;
			return this;
		}

		public RoleBuilder description(String description) {
			this.description = description;
			return this;
		}

		public RoleBuilder screens(List<RoleServices> screens) {
			this.screens = screens;
			return this;
		}

		public RoleBuilder roleService(List<String> roleService) {
			this.roleService = roleService;
			return this;
		}

		public Role build() {
			return new Role(roleId, roleName, description, screens, roleService);
		}
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		Role role = (Role) o;
		return Objects.equals(roleId, role.roleId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(roleId);
	}

	@Override
	public String toString() {
		return "Role{" +
				"roleId='" + roleId + '\'' +
				", roleName='" + roleName + '\'' +
				", description='" + description + '\'' +
				'}';
	}
	
	
	
}
