package com.inspoworks.ats.api.security.model;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Table;
import jakarta.persistence.Id; 
import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;

import java.util.Objects;

@Entity
@Table(name  ="tbl_role_services")
public class RoleServices extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@jakarta.persistence.SequenceGenerator(
	name = "role_service_id_sequence",
	sequenceName = "role_service_id_sequence",
	allocationSize = 1
	)
	@GeneratedValue(
	generator = "role_service_id_sequence", strategy = GenerationType.SEQUENCE
	)
	@Column(name=Constants.ID)
	protected Integer id;
	
	@Column(name=Constants.ROLEID)
	protected Integer roleId;
	
	@Column(name=Constants.SCREENID)
	protected String screenId;
	
	protected String screenName;
	
	@Column(name=Constants.USERID)
	protected String userId;
	
	private Long count;

	 @Column(name = "role_screen_id")
    protected String roleScreenId;

    public String getRoleScreenId() {
        return roleScreenId;
    }

    public void setRoleScreenId(String roleScreenId) {
        this.roleScreenId = roleScreenId;
    }
	public RoleServices() {
	}

	public RoleServices(Integer id, Integer roleId, String screenId, String screenName, String userId, Long count) {
		this.id = id;
		this.roleId = roleId;
		this.screenId = screenId;
		this.screenName = screenName;
		this.userId = userId;
		this.count = count;
	}

	public static RoleServicesBuilder builder() {
		return new RoleServicesBuilder();
	}

	public static class RoleServicesBuilder {
		private Integer id;
		private Integer roleId;
		private String screenId;
		private String screenName;
		private String userId;
		private Long count;

		RoleServicesBuilder() {
		}

		public RoleServicesBuilder id(Integer id) {
			this.id = id;
			return this;
		}

		public RoleServicesBuilder roleId(Integer roleId) {
			this.roleId = roleId;
			return this;
		}

		public RoleServicesBuilder screenId(String screenId) {
			this.screenId = screenId;
			return this;
		}

		public RoleServicesBuilder screenName(String screenName) {
			this.screenName = screenName;
			return this;
		}

		public RoleServicesBuilder userId(String userId) {
			this.userId = userId;
			return this;
		}

		public RoleServicesBuilder count(Long count) {
			this.count = count;
			return this;
		}

		public RoleServices build() {
			return new RoleServices(id, roleId, screenId, screenName, userId, count);
		}
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public Integer getRoleId() {
		return roleId;
	}

	public void setRoleId(Integer roleId) {
		this.roleId = roleId;
	}

	public String getScreenId() {
		return screenId;
	}

	public void setScreenId(String screenId) {
		this.screenId = screenId;
	}

	public String getScreenName() {
		return screenName;
	}

	public void setScreenName(String screenName) {
		this.screenName = screenName;
	}

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public Long getCount() {
		return count;
	}

	public void setCount(Long count) {
		this.count = count;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;
		RoleServices that = (RoleServices) o;
		return Objects.equals(id, that.id);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id);
	}

	@Override
	public String toString() {
		return "RoleServices{" +
				"id=" + id +
				", roleId=" + roleId +
				", screenId='" + screenId + '\'' +
				", screenName='" + screenName + '\'' +
				", userId='" + userId + '\'' +
				", count=" + count +
				'}';
	}
	
}
