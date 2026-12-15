package com.inspoworks.ats.api.base.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table; 
import jakarta.persistence.Id; 
import com.inspoworks.ats.api.base.constant.Constants;

@Entity
@Table( name = "tbl_general_document")
public class GeneralDocument {

	@Id
	@Column(name = Constants.DOCID)
	private String docId;
	
	
	@Column(name = Constants.DOCCONTENT)
	private String docContent;

	public String getDocId() {
		return docId;
	}

	public void setDocId(String docId) {
		this.docId = docId;
	}

	public String getDocContent() {
		return docContent;
	}

	public void setDocContent(String docContent) {
		this.docContent = docContent;
	}

}
