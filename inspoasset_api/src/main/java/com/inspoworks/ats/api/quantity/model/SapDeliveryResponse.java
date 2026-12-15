package com.inspoworks.ats.api.quantity.model;

import java.util.List;

public class SapDeliveryResponse {

	private String odata_metadata;
    private String SqlText;

    private List<DeliveryDto> value;

	public String getOdata_metadata() {
		return odata_metadata;
	}

	public void setOdata_metadata(String odata_metadata) {
		this.odata_metadata = odata_metadata;
	}

	public String getSqlText() {
		return SqlText;
	}

	public void setSqlText(String sqlText) {
		SqlText = sqlText;
	}

	public List<DeliveryDto> getValue() {
		return value;
	}

	public void setValue(List<DeliveryDto> value) {
		this.value = value;
	}

    
}
