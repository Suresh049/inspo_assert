package com.inspoworks.ats.api.masters.dto;

import java.util.List;

import com.inspoworks.ats.api.masters.model.InspectionFormItem;

public class CheckListForms {

	private String formId;
	private String formName;
	
	private List<InspectionFormItem> items;

	public String getFormId() {
		return formId;
	}

	public void setFormId(String formId) {
		this.formId = formId;
	}

	public String getFormName() {
		return formName;
	}

	public void setFormName(String formName) {
		this.formName = formName;
	}

	public List<InspectionFormItem> getItems() {
		return items;
	}

	public void setItems(List<InspectionFormItem> items) {
		this.items = items;
	}
	
	
}
