package com.inspoworks.ats.api.masters.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Table; 
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import com.inspoworks.ats.api.base.model.BaseModel;

@Entity
@Table(name  ="tbl_audit_question")
public class AuditQuestion extends BaseModel{
       
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Id
	private String qnId;
	
	private String category;
	
	@Column(length = 600) 
	private String question;
	
	
	  @Column(name = "asset_type_id")
    private String assetTypeId;
     @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "asset_type_id", insertable = false, updatable = false)
    private AssetType assetType;  

	@jakarta.persistence.Transient 
    private String categoryName;
    
    public AssetType getAssetType() {
        return assetType;
    }

    public void setAssetType(AssetType assetType) {
        this.assetType = assetType;
    }
      public String getAssetTypeId() {
        return assetTypeId;
    }

    public void setAssetTypeId(String assetTypeId) {
        this.assetTypeId = assetTypeId;
    }
	
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
	

	public String getQnId() {
		return qnId;
	}

	public void setQnId(String qnId) {
		this.qnId = qnId;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getQuestion() {
		return question;
	}

	public void setQuestion(String question) {
		this.question = question;
	}
	
	
	
}
