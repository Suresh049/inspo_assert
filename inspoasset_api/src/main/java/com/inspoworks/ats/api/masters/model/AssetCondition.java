package com.inspoworks.ats.api.masters.model;

import java.util.Date;
import java.util.List;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

@Entity
@Table(name = "tbl_asset_condition")
public class AssetCondition extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "conditionId")
	private String conditionId;

	@Column(name = "assetId", nullable = false)
	private String assetId;

	@Column(name = "conditionDate", nullable = false)
	@Temporal(TemporalType.DATE)
	private Date conditionDate;

	@Column(name = "condition", nullable = false)
	private String condition; // EXCELLENT, GOOD, FAIR, POOR, DAMAGED, UNUSABLE

	@Column(name = "conditionScore")
	private Integer conditionScore; // 0-100

	@Column(name = "assessedBy")
	private String assessedBy; // user ID

	@Column(name = "assessorName")
	private String assessorName;

	@Column(name = "assessorTitle")
	private String assessorTitle;

	@Column(name = "conditionNotes", length = 2000)
	private String conditionNotes;

	@ElementCollection
	@Column(name = "photo")
	private List<String> photos; // URLs to condition photos

	@Column(name = "nextAssessmentDate")
	@Temporal(TemporalType.DATE)
	private Date nextAssessmentDate;

	@Column(name = "isCurrent")
	private Boolean isCurrent; // mark current condition

	public String getConditionId() {
		return conditionId;
	}

	public void setConditionId(String conditionId) {
		this.conditionId = conditionId;
	}

	public String getAssetId() {
		return assetId;
	}

	public void setAssetId(String assetId) {
		this.assetId = assetId;
	}

	public Date getConditionDate() {
		return conditionDate;
	}

	public void setConditionDate(Date conditionDate) {
		this.conditionDate = conditionDate;
	}

	public String getCondition() {
		return condition;
	}

	public void setCondition(String condition) {
		this.condition = condition;
	}

	public Integer getConditionScore() {
		return conditionScore;
	}

	public void setConditionScore(Integer conditionScore) {
		this.conditionScore = conditionScore;
	}

	public String getAssessedBy() {
		return assessedBy;
	}

	public void setAssessedBy(String assessedBy) {
		this.assessedBy = assessedBy;
	}

	public String getAssessorName() {
		return assessorName;
	}

	public void setAssessorName(String assessorName) {
		this.assessorName = assessorName;
	}

	public String getAssessorTitle() {
		return assessorTitle;
	}

	public void setAssessorTitle(String assessorTitle) {
		this.assessorTitle = assessorTitle;
	}

	public String getConditionNotes() {
		return conditionNotes;
	}

	public void setConditionNotes(String conditionNotes) {
		this.conditionNotes = conditionNotes;
	}

	public List<String> getPhotos() {
		return photos;
	}

	public void setPhotos(List<String> photos) {
		this.photos = photos;
	}

	public Date getNextAssessmentDate() {
		return nextAssessmentDate;
	}

	public void setNextAssessmentDate(Date nextAssessmentDate) {
		this.nextAssessmentDate = nextAssessmentDate;
	}

	public Boolean getIsCurrent() {
		return isCurrent;
	}

	public void setIsCurrent(Boolean isCurrent) {
		this.isCurrent = isCurrent;
	}

}
