package com.inspoworks.ats.api.dto;

public class FormDto {

	private String formId;
	private String name;
	private String description;
	public FormDto(String formId, String name, String description) {
		super();
		this.formId = formId;
		this.name = name;
		this.description = description;
	}
	public String getFormId() {
		return formId;
	}
	public void setFormId(String formId) {
		this.formId = formId;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	
	
}
