package com.inspoworks.ats.api.quality;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.inspoworks.ats.api.masters.model.ComplaintAttachment;
import com.inspoworks.ats.api.masters.model.ComplaintFollowup;

import jakarta.persistence.*;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Builder;

@Entity
@Table(name = "tbl_complaint_details")
public class ComplaintDetails {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "code", nullable = false, unique = true, length = 50)
	private String code;

	// ── Customer ──────────────────────────────────────────
	@Column(name = "customer_id", length = 50)
	private String customerId;

	@Column(name = "customer_name", nullable = false, length = 200)
	private String customerName;

	@Column(name = "customer_address", length = 500)
	private String customerAddress;

	// ── Service Engineer ──────────────────────────────────
	@Column(name = "service_engineer_id", length = 50)
	private String serviceEngineerId;

	@Column(name = "service_engineer_name", length = 200)
	private String serviceEngineerName;

	// ── Complaint Info ────────────────────────────────────
	@Column(name = "complaint_type", length = 100)
	private String complaintType;

	@Column(name = "complaint_mode", length = 50)
	@Enumerated(EnumType.STRING)
	private ComplaintMode complaintMode;

	@Column(name = "root_cause", columnDefinition = "TEXT")
	private String rootCause;

	@Column(name = "solution_provided", columnDefinition = "TEXT")
	private String solutionProvided;

	@Column(name = "complaint_details", columnDefinition = "TEXT")
	private String complaintDetails;

	@Column(name = "complaint_status", length = 30)
	@Enumerated(EnumType.STRING)
	private ComplaintStatus complaintStatus;

	@Column(name = "closed_remark", columnDefinition = "TEXT")
	private String closedRemark;

	@Column(name = "priority", length = 20)
	@Enumerated(EnumType.STRING)
	private ComplaintPriority priority;

	@Column(name = "complaint_date")
	private LocalDate complaintDate;

	// ── Associations ──────────────────────────────────────
	@OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
	@JsonIgnore
	@Builder.Default
	@JsonManagedReference
	private List<ComplaintImage> images = new ArrayList<>();

	@OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
	@Builder.Default
	@JsonManagedReference
	private List<ComplaintFollowup> followups = new ArrayList<>();

	@OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
	@Builder.Default
	@JsonManagedReference
	private List<ComplaintAttachment> attachments = new ArrayList<>();

	@OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
	@Builder.Default
	@JsonManagedReference
	private List<ComplaintProduct> productList;

	// ── Audit ─────────────────────────────────────────────
	@CreationTimestamp
	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@Column(name = "created_by", length = 100)
	private String createdBy;

	@Column(name = "updated_by", length = 100)
	private String updatedBy;

	@Column(name = "complaint_no", nullable = false, length = 50)
	private String complaintNo;

	@Column(name = "gr_number")
	private String grNumber;
	
	@Column(name = "document_number")
	private String documentNumber;
	@Column(name = "document_name")
	private String documentName;

	// ── CAPA ────────────────────────────────────────────────
	@Column(name = "corrective_action", columnDefinition = "TEXT")
	private String correctiveAction;

	@Column(name = "preventive_action", columnDefinition = "TEXT")
	private String preventiveAction;

	public String getCorrectiveAction() {
		return correctiveAction;
	}

	public void setCorrectiveAction(String correctiveAction) {
		this.correctiveAction = correctiveAction;
	}

	public String getPreventiveAction() {
		return preventiveAction;
	}

	public void setPreventiveAction(String preventiveAction) {
		this.preventiveAction = preventiveAction;
	}

	public String getGrNumber() {
		return grNumber;
	}

	public void setGrNumber(String grNumber) {
		this.grNumber = grNumber;
	}

	public String getComplaintNo() {
		return complaintNo;
	}

	public void setComplaintNo(String complaintNo) {
		this.complaintNo = complaintNo;
	}

	// ── Enums ─────────────────────────────────────────────
	public enum ComplaintStatus {
		OPEN, IN_PROGRESS, RESOLVED, CLOSED, REJECTED, INACTIVE, RETURNED
	}

	public enum ComplaintPriority {
		LOW, MEDIUM, HIGH, CRITICAL
	}

	public enum ComplaintMode {
		PHONE_CALL, EMAIL, IN_PERSON, ONLINE, OTHER
	}

	// ── Helper methods ────────────────────────────────────
	public void addImage(ComplaintImage image) {
		images.add(image);
		image.setComplaint(this);
	}

	public void addFollowup(ComplaintFollowup followup) {
		followups.add(followup);
		followup.setComplaint(this);
	}

	public void addAttachment(ComplaintAttachment attachment) {
		attachments.add(attachment);
		attachment.setComplaint(this);
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public String getCustomerId() {
		return customerId;
	}

	public void setCustomerId(String customerId) {
		this.customerId = customerId;
	}

	public String getCustomerName() {
		return customerName;
	}

	public void setCustomerName(String customerName) {
		this.customerName = customerName;
	}

	public String getCustomerAddress() {
		return customerAddress;
	}

	public void setCustomerAddress(String customerAddress) {
		this.customerAddress = customerAddress;
	}

	public String getServiceEngineerId() {
		return serviceEngineerId;
	}

	public void setServiceEngineerId(String serviceEngineerId) {
		this.serviceEngineerId = serviceEngineerId;
	}

	public String getServiceEngineerName() {
		return serviceEngineerName;
	}

	public void setServiceEngineerName(String serviceEngineerName) {
		this.serviceEngineerName = serviceEngineerName;
	}

	public String getComplaintType() {
		return complaintType;
	}

	public void setComplaintType(String complaintType) {
		this.complaintType = complaintType;
	}

	public ComplaintMode getComplaintMode() {
		return complaintMode;
	}

	public void setComplaintMode(ComplaintMode complaintMode) {
		this.complaintMode = complaintMode;
	}

	public String getRootCause() {
		return rootCause;
	}

	public void setRootCause(String rootCause) {
		this.rootCause = rootCause;
	}

	public String getSolutionProvided() {
		return solutionProvided;
	}

	public void setSolutionProvided(String solutionProvided) {
		this.solutionProvided = solutionProvided;
	}

	public String getComplaintDetails() {
		return complaintDetails;
	}

	public void setComplaintDetails(String complaintDetails) {
		this.complaintDetails = complaintDetails;
	}

	public ComplaintStatus getComplaintStatus() {
		return complaintStatus;
	}

	public void setComplaintStatus(ComplaintStatus complaintStatus) {
		this.complaintStatus = complaintStatus;
	}

	public String getClosedRemark() {
		return closedRemark;
	}

	public void setClosedRemark(String closedRemark) {
		this.closedRemark = closedRemark;
	}

	public ComplaintPriority getPriority() {
		return priority;
	}

	public void setPriority(ComplaintPriority priority) {
		this.priority = priority;
	}

	public LocalDate getComplaintDate() {
		return complaintDate;
	}

	public void setComplaintDate(LocalDate complaintDate) {
		this.complaintDate = complaintDate;
	}

	public List<ComplaintImage> getImages() {
		return images;
	}

	public void setImages(List<ComplaintImage> images) {
		this.images = images;
	}

	public List<ComplaintFollowup> getFollowups() {
		return followups;
	}

	public void setFollowups(List<ComplaintFollowup> followups) {
		this.followups = followups;
	}

	public List<ComplaintAttachment> getAttachments() {
		return attachments;
	}

	public void setAttachments(List<ComplaintAttachment> attachments) {
		this.attachments = attachments;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	public String getUpdatedBy() {
		return updatedBy;
	}

	public void setUpdatedBy(String updatedBy) {
		this.updatedBy = updatedBy;
	}

	public List<ComplaintProduct> getProductList() {
		return productList;
	}

	public void setProductList(List<ComplaintProduct> productList) {
		this.productList = productList;
	}

	public String getDocumentNumber() {
		return documentNumber;
	}

	public void setDocumentNumber(String documentNumber) {
		this.documentNumber = documentNumber;
	}

	public String getDocumentName() {
		return documentName;
	}

	public void setDocumentName(String documentName) {
		this.documentName = documentName;
	}

     
}