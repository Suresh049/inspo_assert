package com.inspoworks.ats.api.base.model;

import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id; 
import com.inspoworks.ats.api.base.constant.Constants;

 
@Entity
@Table(name ="tbl_list_value")
public class ListValue extends BaseModel{
	 private static final long serialVersionUID = 2405132041950251807L;

	

	@Id
	@Column(name = Constants.KEY)
	private String key;
	
	@Column(name=Constants.DESCRIPTION)
	private String description;
	
	
	
	@Column(name=Constants.VALUES)
	@ElementCollection
	private List<Domain> values;

   public String getKey() {
		return key;
	}



	public void setKey(String key) {
		this.key = key;
	}



	public String getDescription() {
		return description;
	}



	public void setDescription(String description) {
		this.description = description;
	}



	public List<Domain> getValues() {
		return values;
	}



	public void setValues(List<Domain> values) {
		this.values = values;
	}



	public static long getSerialversionuid() {
		return serialVersionUID;
	}
	
	
	
	
	


}
