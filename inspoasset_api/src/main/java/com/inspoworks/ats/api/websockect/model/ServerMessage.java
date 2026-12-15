package com.inspoworks.ats.api.websockect.model;

import java.time.Instant;

public class ServerMessage {
	private String content;
    private String timestamp;
    private String type;

    public ServerMessage(String content) {
        this.content = content;
        this.timestamp = Instant.now().toString();
    }

    public ServerMessage(String content,String type) {
        this.content = content;
        this.timestamp = Instant.now().toString();
        this.type=type;
    }
	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public String getTimestamp() {
		return timestamp;
	}

	public void setTimestamp(String timestamp) {
		this.timestamp = timestamp;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}
    
}
