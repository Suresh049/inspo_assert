package com.inspoworks.ats.api.masters.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table; 
import jakarta.persistence.Id; 

import com.inspoworks.ats.api.base.constant.Constants;

@Entity
@Table(name  ="tbl_incident_query")
public class IncidentQuery {

	@Id
	@Column(name = Constants.ID)
	private String id;

	@Column(name = Constants.INCIDENTID)
	private String incidentId;

	@Column(name = Constants.USERID)
	private String userId;
	
	@Column(name = Constants.NAME)
	private String name;

	@Column(name = Constants.QUERY , columnDefinition = "TEXT") 
	private String query;

	@Column(name = Constants.DATE)
	private LocalDateTime date;

	
	
	
	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getIncidentId() {
		return incidentId;
	}

	public void setIncidentId(String incidentId) {
		this.incidentId = incidentId;
	}

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public String getQuery() {
		return query;
	}

	public void setQuery(String query) {
		this.query = query;
	}

	public LocalDateTime getDate() {
		return date;
	}

	public void setDate(LocalDateTime date) {
		this.date = date;
	}

}
