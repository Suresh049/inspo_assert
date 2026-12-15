package com.inspoworks.ats.api.masters.model;

import java.io.Serializable;
import java.util.Date;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;  
import jakarta.persistence.Id; 
import org.springframework.format.annotation.DateTimeFormat;

@Entity
@Table(name  = "event_formattedmessage")
public class FormattedMessage implements Serializable {

    /**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	@Id
	private String adaptorId;
    private String adaptorName;
    private String adaptorType;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Date createdTime;
    private String messageType;
    private String message;
//    @Id/
    private String messageId;
    private String deviceId;
    private String veteranId;
    private String messageOn;
	
	public String getAdaptorId() {
		return adaptorId;
	}
	public void setAdaptorId(String adaptorId) {
		this.adaptorId = adaptorId;
	}
	public String getAdaptorName() {
		return adaptorName;
	}
	public void setAdaptorName(String adaptorName) {
		this.adaptorName = adaptorName;
	}
	public String getAdaptorType() {
		return adaptorType;
	}
	public void setAdaptorType(String adaptorType) {
		this.adaptorType = adaptorType;
	}
	public Date getCreatedTime() {
		return createdTime;
	}
	public void setCreatedTime(Date createdTime) {
		this.createdTime = createdTime;
	}
	public String getMessageType() {
		return messageType;
	}
	public void setMessageType(String messageType) {
		this.messageType = messageType;
	}
	public String getMessage() {
		return message;
	}
	public void setMessage(String message) {
		this.message = message;
	}
	public String getMessageId() {
		return messageId;
	}
	public void setMessageId(String messageId) {
		this.messageId = messageId;
	}
	public String getDeviceId() {
		return deviceId;
	}
	public void setDeviceId(String deviceId) {
		this.deviceId = deviceId;
	}
	public String getVeteranId() {
		return veteranId;
	}
	public void setVeteranId(String veteranId) {
		this.veteranId = veteranId;
	}
	public String getMessageOn() {
		return messageOn;
	}
	public void setMessageOn(String messageOn) {
		this.messageOn = messageOn;
	}

    
    
    
}
