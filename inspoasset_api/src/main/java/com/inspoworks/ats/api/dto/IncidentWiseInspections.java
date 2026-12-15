package com.inspoworks.ats.api.dto;

import org.springframework.data.domain.Page;

import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.model.Incident;

public class IncidentWiseInspections {

	private Incident incident;
	private Page<Inspection> inspectionData;
	public Incident getIncident() {
		return incident;
	}
	public void setIncident(Incident incident) {
		this.incident = incident;
	}
	public Page<Inspection> getInspectionData() {
		return inspectionData;
	}
	public void setInspectionData(Page<Inspection> inspectionData) {
		this.inspectionData = inspectionData;
	}
	
	
}
