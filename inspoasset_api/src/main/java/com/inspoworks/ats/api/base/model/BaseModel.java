package com.inspoworks.ats.api.base.model;
 import java.io.Serializable;
import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.inspoworks.ats.api.base.constant.Constants;

@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public class BaseModel implements Serializable {
	
	private static final long serialVersionUID = 1L;

	@CreatedDate
 	@Temporal(TemporalType.DATE)
	@Column(name = Constants.CREATEDON)
	protected Date createdOn;

 	@LastModifiedDate
  	@Temporal(TemporalType.DATE)
	@Column(name = Constants.MODIFIEDON)	
	protected Date modifiedOn;
	
 	@CreatedBy
	@Column(name = Constants.CREATEDBY)
	protected String createdBy;

	@Column(name = Constants.MODIFIEDBY)
	@LastModifiedBy
	protected String modifiedBy;  
	
	

	@Column(name = Constants.VERSIONNO)
	@Version
	protected Integer versionNo;

//	@Column(name = Constants.ORGID)
//	protected String orgId;
	
	

	public Date getCreatedOn() {
		return createdOn;
	}

	public void setCreatedOn(Date createdOn) {
		this.createdOn = createdOn;
	}

	public Date getModifiedOn() {
		return modifiedOn;
	}

	public void setModifiedOn(Date modifiedOn) {
		this.modifiedOn = modifiedOn;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	public String getModifiedBy() {
		return modifiedBy;
	}

	public void setModifiedBy(String modifiedBy) {
		this.modifiedBy = modifiedBy;

	}

	public Integer getVersionNo() {
		return versionNo;
	}

	public void setVersionNo(Integer versionNo) {
		this.versionNo = versionNo;
	}

	@Override
	public String toString() {
		return "BaseModel [createdOn=" + createdOn + ", modifiedOn=" + modifiedOn + ", createdBy=" + createdBy
				+ ", modifiedBy=" + modifiedBy + ", versionNo=" + versionNo + "]";
	}

//	public String getOrgId() {
//		return orgId;
//	}
//
//	public void setOrgId(String orgId) {
//		this.orgId = orgId;
//	}

	


}
