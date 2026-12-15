package com.inspoworks.ats.api.base.model;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;  
import jakarta.persistence.Id; 
import com.inspoworks.ats.api.base.constant.Constants;

@Entity
@Table(name = "tbl_list_kye_value")
public class Domain implements Serializable{

	
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 1905122041960251207L;

	@Id
	@Column(name=Constants.CODE)
    private String code;
	
	@Column(name=Constants.NAME)
    private String name;
    
	public String getCode() {
		return code;
	}
	public void setCode(String code) {
		this.code = code;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
 
    
    
}
