package com.inspoworks.ats.api.quantity.model;

import java.util.List;

public class SapDeliveryItemResponse {

	   
	    private String metadata;

	    private String SqlText;

	    private List<DeliveryItemDto> value;

		public String getMetadata() {
			return metadata;
		}

		public void setMetadata(String metadata) {
			this.metadata = metadata;
		}

		public String getSqlText() {
			return SqlText;
		}

		public void setSqlText(String sqlText) {
			SqlText = sqlText;
		}

		public List<DeliveryItemDto> getValue() {
			return value;
		}

		public void setValue(List<DeliveryItemDto> value) {
			this.value = value;
		}
	    
	    
}
