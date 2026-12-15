package com.inspoworks.ats.api.quantity.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class SpareItemResponse {

    @JsonProperty("odata.metadata")
    private String metadata;

    @JsonProperty("SqlText")
    private String sqlText;

    private List<SpareItem> value;

	public String getMetadata() {
		return metadata;
	}

	public void setMetadata(String metadata) {
		this.metadata = metadata;
	}

	public String getSqlText() {
		return sqlText;
	}

	public void setSqlText(String sqlText) {
		this.sqlText = sqlText;
	}

	public List<SpareItem> getValue() {
		return value;
	}

	public void setValue(List<SpareItem> value) {
		this.value = value;
	}
    
    

    
}
