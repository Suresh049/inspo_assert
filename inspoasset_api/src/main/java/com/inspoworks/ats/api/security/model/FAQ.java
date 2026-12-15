package com.inspoworks.ats.api.security.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table; 
import jakarta.persistence.Id; 
import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;

@Entity
@Table(name  ="tbl_faq")
public class FAQ extends BaseModel {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	@Column(name = Constants.QUESTION)
	private String question;

	@Column(name =Constants.ANSWER)
	private String answer;

	@Column(name = Constants.TYPE)
	private String type;

	@Id
	@Column(name = Constants.FAQID)
	private String faqId;

	public String getQuestion() {
		return question;
	}

	public void setQuestion(String question) {
		this.question = question;
	}

	public String getAnswer() {
		return answer;
	}

	public void setAnswer(String answer) {
		this.answer = answer;
	}

	public String getFaqId() {
		return faqId;
	}

	public void setFaqId(String faqId) {
		this.faqId = faqId;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

}
