package com.inspoworks.ats.api.almaha;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SerialNumber {
	@JsonProperty("InternalSerialNumber")
	private String internalSerialNumber;

	public String getInternalSerialNumber() {
		return internalSerialNumber;
	}

	public void setInternalSerialNumber(String internalSerialNumber) {
		this.internalSerialNumber = internalSerialNumber;
	}
	
	
}
