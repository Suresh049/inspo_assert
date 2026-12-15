package com.inspoworks.ats.api.almaha;

import com.fasterxml.jackson.annotation.JsonProperty;

public class WarehouseDto {

	    @JsonProperty("WarehouseCode")
	    private String warehouseCode;

	    @JsonProperty("WarehouseName")
	    private String warehouseName;

		public String getWarehouseCode() {
			return warehouseCode;
		}

		public void setWarehouseCode(String warehouseCode) {
			this.warehouseCode = warehouseCode;
		}

		public String getWarehouseName() {
			return warehouseName;
		}

		public void setWarehouseName(String warehouseName) {
			this.warehouseName = warehouseName;
		}
	    
	    
}
