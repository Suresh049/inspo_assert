package com.inspoworks.ats.api.masters.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "tbl_inspection_form_item")
public class InspectionFormItem {

	private static final long serialVersionUID = 1L;

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

	@Column(name = "form_id", nullable = false)
	private String formId;
	
	@Column(name = "spare_id", nullable = false)
	private String spareId;

	@Column(name = "sequence", nullable = false)
	private Integer sequence = 0;

	@Column(name = "label", nullable = false, length = 500)
	private String label;

	@Column(name = "item_type", nullable = false, length = 30)
	private String itemType;

	@Column(name = "required")
	private Boolean required = false;

	/** Comma-separated or JSON array string for SINGLE_CHOICE options */
	@Column(name = "options_json", length = 2000)
	private String optionsJson;
	
	@Transient
	private String value;

	@Transient
	private String partName;
	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getFormId() {
		return formId;
	}

	public void setFormId(String formId) {
		this.formId = formId;
	}

	public Integer getSequence() {
		return sequence;
	}

	public void setSequence(Integer sequence) {
		this.sequence = sequence;
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(String label) {
		this.label = label;
	}

	public String getItemType() {
		return itemType;
	}

	public void setItemType(String itemType) {
		this.itemType = itemType;
	}

	public Boolean getRequired() {
		return required;
	}

	public void setRequired(Boolean required) {
		this.required = required;
	}

	public String getOptionsJson() {
		return optionsJson;
	}

	public void setOptionsJson(String optionsJson) {
		this.optionsJson = optionsJson;
	}

	/** Parse options from stored string (comma-separated or JSON array) */
	public List<String> getOptions() {
		if (optionsJson == null || optionsJson.isBlank()) return new ArrayList<>();
		if (optionsJson.trim().startsWith("[")) {
			String s = optionsJson.trim().replaceAll("^\\[|\\]$|\"", "");
			if (s.isEmpty()) return new ArrayList<>();
			return Arrays.stream(s.split(",")).map(String::trim).filter(x -> !x.isEmpty()).collect(Collectors.toList());
		}
		return Arrays.stream(optionsJson.split(",")).map(String::trim).filter(x -> !x.isEmpty()).collect(Collectors.toList());
	}

	public void setOptions(List<String> options) {
		if (options == null || options.isEmpty()) {
			this.optionsJson = null;
			return;
		}
		this.optionsJson = "[\"" + String.join("\",\"", options) + "\"]";
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		this.value = value;
	}

	public String getSpareId() {
		return spareId;
	}

	public void setSpareId(String spareId) {
		this.spareId = spareId;
	}

	public String getPartName() {
		return partName;
	}

	public void setPartName(String partName) {
		this.partName = partName;
	}
	
}
