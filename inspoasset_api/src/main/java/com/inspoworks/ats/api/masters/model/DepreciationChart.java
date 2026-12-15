package com.inspoworks.ats.api.masters.model;

import java.util.List;

import com.inspoworks.ats.api.masters.model.Depreciation;


public class DepreciationChart {

	private List<Depreciation> depreciations;
	
	private List<String> year;
	
	private List<Integer> values;

	public List<Depreciation> getDepreciations() {
		return depreciations;
	}

	public void setDepreciations(List<Depreciation> depreciations) {
		this.depreciations = depreciations;
	}

	public List<String> getYear() {
		return year;
	}

	public void setYear(List<String> year) {
		this.year = year;
	}

	public List<Integer> getValues() {
		return values;
	}

	public void setValues(List<Integer> values) {
		this.values = values;
	}
	
	
	
}
