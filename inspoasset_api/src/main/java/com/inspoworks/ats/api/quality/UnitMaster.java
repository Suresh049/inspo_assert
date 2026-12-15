package com.inspoworks.ats.api.quality;

import com.inspoworks.ats.api.base.model.BaseModel;

import jakarta.persistence.*;

@Entity
@Table(name = "tbl_unit_master")
public class UnitMaster extends BaseModel{
 
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
 
    /** SAP AbsEntry — nullable for manually added units */
    @Column(name = "abs_entry")
    private Integer absEntry;
 
    /** SAP Code / display name e.g. "Kgs", "Nos" */
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public Integer getAbsEntry() {
		return absEntry;
	}

	public void setAbsEntry(Integer absEntry) {
		this.absEntry = absEntry;
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}
 
//    @Column(name = "status", length = 20)
//    private String status = "ACTIVE";   // ACTIVE | INACTIVE
// 
//    @Column(name = "remarks", columnDefinition = "TEXT")
//    private String remarks;
 
 
}
