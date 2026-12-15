package com.inspoworks.ats.api.security.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import jakarta.persistence.Id;


import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;

@Entity
@Table(name  ="tbl_mail_template")
public class EmailTemplate extends BaseModel {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = Constants.MAILTEMPLATEID)
	private String mailTemplateId;

	@Column(name = Constants.SUBJECT)
	private String subject;

	
  	@Column(name = Constants.MAILTEMPLATE  , columnDefinition = "TEXT") 
	private String mailTemplate;

	public String getMailTemplateId() {
		return mailTemplateId;
	}

	public void setMailTemplateId(String mailTemplateId) {
		this.mailTemplateId = mailTemplateId;
	}

	public String getSubject() {
		return subject;
	}

	public void setSubject(String subject) {
		this.subject = subject;
	}

	public String getMailTemplate() {
		return mailTemplate;
	}

	public void setMailTemplate(String mailTemplate) {
		this.mailTemplate = mailTemplate;
	}

}
