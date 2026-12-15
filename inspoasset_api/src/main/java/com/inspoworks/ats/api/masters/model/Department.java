package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.model.Asset;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_department")
public class Department extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = Constants.DEPARTMENTID)
	protected String departmentId;

	@Column(name = Constants.DEPARTMENTNAME)
	protected String departmentName;

	@Column(name = "siteId")
	protected String siteId;

	@Column(name = "impact")
	protected String impact;

	@Column(name = "description")
	protected String description;

	@OneToOne(cascade = CascadeType.ALL)
	@JoinColumn(name = "audit_id", referencedColumnName = "auditId")
	private AssetAudit departmentAudit;

	@OneToOne(cascade = CascadeType.ALL)
	@JoinColumn(name = "asset_id", referencedColumnName = "assetId")
	private Asset departmentAsset;
	@Column(name = "status", nullable = false)
private String status = "Active";

public String getStatus() { return status; }
public void setStatus(String status) { this.status = status; }

	public String getDepartmentId() {
		return departmentId;
	}

	public void setDepartmentId(String departmentId) {
		this.departmentId = departmentId;
	}

	public String getDepartmentName() {
		return departmentName;
	}

	public void setDepartmentName(String departmentName) {
		this.departmentName = departmentName;
	}

	public String getSiteId() {
		return siteId;
	}

	public void setSiteId(String siteId) {
		this.siteId = siteId;
	}

	public String getImpact() {
		return impact;
	}

	public void setImpact(String impact) {
		this.impact = impact;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public AssetAudit getDepartmentAudit() {
		return departmentAudit;
	}

	public void setDepartmentAudit(AssetAudit departmentAudit) {
		this.departmentAudit = departmentAudit;
	}

	public Asset getDepartmentAsset() {
		return departmentAsset;
	}

	public void setDepartmentAsset(Asset departmentAsset) {
		this.departmentAsset = departmentAsset;
	}

}
