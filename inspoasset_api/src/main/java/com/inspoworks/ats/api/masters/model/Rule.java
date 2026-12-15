package com.inspoworks.ats.api.masters.model;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.base.util.CommonUtil;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;


@Entity
@Table(name  = "tbl_rule")
public class Rule extends BaseModel{
	
	private static final long serialVersionUID = 9221088171970878295L;
	
	public Rule() {
		super();
		
	}
	
	public Rule(String ruleId, String dataSourceId, String ruleName, String status) {
		super();
		this.ruleId = ruleId;
		this.dataSourceId = dataSourceId;
		this.ruleName = ruleName;
		this.status = status;
	}

	@Id
	@Column(name = Constants.RULEID)
	private String ruleId;
	
	@Column(name =Constants.DATASOURCEID)
	private String dataSourceId;

	@Column(name = Constants.RULENAME)
	private String ruleName;
	


	@Column(name = Constants.STATUS)
	private String status;

	public String getRuleId() {
		return ruleId;
	}

	public void setRuleId(String ruleId) {
		this.ruleId = ruleId;
	}

	public String getDataSourceId() {
		return dataSourceId;
	}

	public void setDataSourceId(String dataSourceId) {
		this.dataSourceId = dataSourceId;
	}

	public String getRuleName() {
		return ruleName!=null?CommonUtil.firstLetterCapital(ruleName):ruleName;
	}

	public void setRuleName(String ruleName) {
		this.ruleName = ruleName;
	}


	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}


	


}
