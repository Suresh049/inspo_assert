package com.inspoworks.ats.api.masters.model;

import java.util.Date;
import java.util.List;

import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.Parameter;
import org.springframework.data.annotation.Transient;

import com.inspoworks.ats.api.StringSequenceIdGenerator;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.model.Asset;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_asset_audit")
public class AssetAudit extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "auditId")
	private String auditId;

	private String auditName;

	private String auditStatus;

	private String auditBy;

	private Date startDate;

	private Date endDate;

	private Date extendDate;

	private String siteId;

	private String department;

	private String locationId;

	private String category;

	private String roomId;

	@Transient
	private String departmentName;
	@Transient
	private String categoryName;
	@Transient
	private String siteName;
	@Transient
	private String buildingName;
	@Transient
	private String roomName;
	@Transient
	private String auditByName;
	@ElementCollection
	@Transient
	private List<Asset> assets;
	@Transient
	private Long totalCount;
	@Transient
	private Long scannedCount;

	public String getAuditId() {
		return auditId;
	}

	public void setAuditId(String auditId) {
		this.auditId = auditId;
	}

	public String getAuditName() {
		return auditName;
	}

	public void setAuditName(String auditName) {
		this.auditName = auditName;
	}

	public String getAuditStatus() {
		return auditStatus;
	}

	public void setAuditStatus(String auditStatus) {
		this.auditStatus = auditStatus;
	}

	public String getAuditBy() {
		return auditBy;
	}

	public void setAuditBy(String auditBy) {
		this.auditBy = auditBy;
	}

	public Date getStartDate() {
		return startDate;
	}

	public void setStartDate(Date startDate) {
		this.startDate = startDate;
	}

	public Date getEndDate() {
		return endDate;
	}

	public void setEndDate(Date endDate) {
		this.endDate = endDate;
	}

	public Date getExtendDate() {
		return extendDate;
	}

	public void setExtendDate(Date extendDate) {
		this.extendDate = extendDate;
	}

	public String getSiteId() {
		return siteId;
	}

	public void setSiteId(String siteId) {
		this.siteId = siteId;
	}

	public String getDepartment() {
		return department;
	}

	public void setDepartment(String department) {
		this.department = department;
	}

	public String getLocationId() {
		return locationId;
	}

	public void setLocationId(String locationId) {
		this.locationId = locationId;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getRoomId() {
		return roomId;
	}

	public void setRoomId(String roomId) {
		this.roomId = roomId;
	}

	public String getDepartmentName() {
		return departmentName;
	}

	public void setDepartmentName(String departmentName) {
		this.departmentName = departmentName;
	}

	public String getCategoryName() {
		return categoryName;
	}

	public void setCategoryName(String categoryName) {
		this.categoryName = categoryName;
	}

	public String getSiteName() {
		return siteName;
	}

	public void setSiteName(String siteName) {
		this.siteName = siteName;
	}

	public String getBuildingName() {
		return buildingName;
	}

	public void setBuildingName(String buildingName) {
		this.buildingName = buildingName;
	}

	public String getRoomName() {
		return roomName;
	}

	public void setRoomName(String roomName) {
		this.roomName = roomName;
	}

	public String getAuditByName() {
		return auditByName;
	}

	public void setAuditByName(String auditByName) {
		this.auditByName = auditByName;
	}

	public List<Asset> getAssets() {
		return assets;
	}

	public void setAssets(List<Asset> assets) {
		this.assets = assets;
	}

	public Long getTotalCount() {
		return totalCount;
	}

	public void setTotalCount(Long totalCount) {
		this.totalCount = totalCount;
	}

	public Long getScannedCount() {
		return scannedCount;
	}

	public void setScannedCount(Long scannedCount) {
		this.scannedCount = scannedCount;
	}

	public AssetAudit(String auditId, String auditName, String auditStatus, String auditBy, Date startDate,
			Date endDate, Date extendDate, String siteId, String department, String locationId, String category,
			String roomId, String departmentName, String categoryName, String siteName, String buildingName,
			String roomName, String auditByName, List<Asset> assets, Long totalCount, Long scannedCount) {
		super();
		this.auditId = auditId;
		this.auditName = auditName;
		this.auditStatus = auditStatus;
		this.auditBy = auditBy;
		this.startDate = startDate;
		this.endDate = endDate;
		this.extendDate = extendDate;
		this.siteId = siteId;
		this.department = department;
		this.locationId = locationId;
		this.category = category;
		this.roomId = roomId;
		this.departmentName = departmentName;
		this.categoryName = categoryName;
		this.siteName = siteName;
		this.buildingName = buildingName;
		this.roomName = roomName;
		this.auditByName = auditByName;
		this.assets = assets;
		this.totalCount = totalCount;
		this.scannedCount = scannedCount;
	}

	public AssetAudit() {
		super();
	}

	public static AssetAuditBuilder builder() {
		return new AssetAuditBuilder();
	}

	public static class AssetAuditBuilder {
		private String auditId;
		private String auditName;
		private String auditStatus;
		private String auditBy;
		private Date startDate;
		private Date endDate;
		private Date extendDate;
		private String siteId;
		private String department;
		private String locationId;
		private String category;
		private String roomId;
		private String departmentName;
		private String categoryName;
		private String siteName;
		private String buildingName;
		private String roomName;
		private String auditByName;
		private List<Asset> assets;
		private Long totalCount;
		private Long scannedCount;

		AssetAuditBuilder() {
		}

		public AssetAuditBuilder auditId(String auditId) {
			this.auditId = auditId;
			return this;
		}

		public AssetAuditBuilder auditName(String auditName) {
			this.auditName = auditName;
			return this;
		}

		public AssetAuditBuilder auditStatus(String auditStatus) {
			this.auditStatus = auditStatus;
			return this;
		}

		public AssetAuditBuilder auditBy(String auditBy) {
			this.auditBy = auditBy;
			return this;
		}

		public AssetAuditBuilder startDate(Date startDate) {
			this.startDate = startDate;
			return this;
		}

		public AssetAuditBuilder endDate(Date endDate) {
			this.endDate = endDate;
			return this;
		}

		public AssetAuditBuilder extendDate(Date extendDate) {
			this.extendDate = extendDate;
			return this;
		}

		public AssetAuditBuilder siteId(String siteId) {
			this.siteId = siteId;
			return this;
		}

		public AssetAuditBuilder department(String department) {
			this.department = department;
			return this;
		}

		public AssetAuditBuilder locationId(String locationId) {
			this.locationId = locationId;
			return this;
		}

		public AssetAuditBuilder category(String category) {
			this.category = category;
			return this;
		}

		public AssetAuditBuilder roomId(String roomId) {
			this.roomId = roomId;
			return this;
		}

		public AssetAuditBuilder departmentName(String departmentName) {
			this.departmentName = departmentName;
			return this;
		}

		public AssetAuditBuilder categoryName(String categoryName) {
			this.categoryName = categoryName;
			return this;
		}

		public AssetAuditBuilder siteName(String siteName) {
			this.siteName = siteName;
			return this;
		}

		public AssetAuditBuilder buildingName(String buildingName) {
			this.buildingName = buildingName;
			return this;
		}

		public AssetAuditBuilder roomName(String roomName) {
			this.roomName = roomName;
			return this;
		}

		public AssetAuditBuilder auditByName(String auditByName) {
			this.auditByName = auditByName;
			return this;
		}

		public AssetAuditBuilder assets(List<Asset> assets) {
			this.assets = assets;
			return this;
		}

		public AssetAuditBuilder totalCount(Long totalCount) {
			this.totalCount = totalCount;
			return this;
		}

		public AssetAuditBuilder scannedCount(Long scannedCount) {
			this.scannedCount = scannedCount;
			return this;
		}

		public AssetAudit build() {
			return new AssetAudit(auditId, auditName, auditStatus, auditBy, startDate, endDate, extendDate, siteId,
					department, locationId, category, roomId, departmentName, categoryName, siteName, buildingName,
					roomName, auditByName, assets, totalCount, scannedCount);
		}
	}

}
