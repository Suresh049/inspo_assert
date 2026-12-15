package com.inspoworks.ats.api.masters.model;

import java.util.Date;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

@Entity
@Table(name = "conflict_of_interest")
public class ConflictOfInterest extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "id")
	private String id;

	@Column(name = "user_id", nullable = false)
	private String userId;

	@Column(name = "user_name")
	private String userName;

	@Column(name = "user_email")
	private String userEmail;

	@Column(name = "declaration_type", nullable = false, length = 50)
	private String declarationType; // FINANCIAL, PERSONAL, PROFESSIONAL

	@Column(name = "entity_type", nullable = false, length = 100)
	private String entityType; // VENDOR, CONTRACT, ASSET, etc.

	@Column(name = "entity_id", nullable = false, length = 255)
	private String entityId;

	@Column(name = "entity_name", length = 255)
	private String entityName;

	@Column(name = "relationship", nullable = false, length = 50)
	private String relationship; // OWNER, EMPLOYEE, CONSULTANT, FAMILY, OTHER

	@Column(name = "description", nullable = false, columnDefinition = "TEXT")
	private String description;

	@Column(name = "status", nullable = false, length = 20)
	private String status; // PENDING, APPROVED, REJECTED, RESOLVED, EXPIRED

	@Column(name = "declared_date", nullable = false)
	@Temporal(TemporalType.TIMESTAMP)
	private Date declaredDate;

	@Column(name = "reviewed_by", length = 255)
	private String reviewedBy; // User ID of reviewer

	@Column(name = "reviewed_date")
	@Temporal(TemporalType.TIMESTAMP)
	private Date reviewedDate;

	@Column(name = "review_comments", columnDefinition = "TEXT")
	private String reviewComments;

	@Column(name = "notes", columnDefinition = "TEXT")
	private String notes;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public String getUserName() {
		return userName;
	}

	public void setUserName(String userName) {
		this.userName = userName;
	}

	public String getUserEmail() {
		return userEmail;
	}

	public void setUserEmail(String userEmail) {
		this.userEmail = userEmail;
	}

	public String getDeclarationType() {
		return declarationType;
	}

	public void setDeclarationType(String declarationType) {
		this.declarationType = declarationType;
	}

	public String getEntityType() {
		return entityType;
	}

	public void setEntityType(String entityType) {
		this.entityType = entityType;
	}

	public String getEntityId() {
		return entityId;
	}

	public void setEntityId(String entityId) {
		this.entityId = entityId;
	}

	public String getEntityName() {
		return entityName;
	}

	public void setEntityName(String entityName) {
		this.entityName = entityName;
	}

	public String getRelationship() {
		return relationship;
	}

	public void setRelationship(String relationship) {
		this.relationship = relationship;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Date getDeclaredDate() {
		return declaredDate;
	}

	public void setDeclaredDate(Date declaredDate) {
		this.declaredDate = declaredDate;
	}

	public String getReviewedBy() {
		return reviewedBy;
	}

	public void setReviewedBy(String reviewedBy) {
		this.reviewedBy = reviewedBy;
	}

	public Date getReviewedDate() {
		return reviewedDate;
	}

	public void setReviewedDate(Date reviewedDate) {
		this.reviewedDate = reviewedDate;
	}

	public String getReviewComments() {
		return reviewComments;
	}

	public void setReviewComments(String reviewComments) {
		this.reviewComments = reviewComments;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

}
