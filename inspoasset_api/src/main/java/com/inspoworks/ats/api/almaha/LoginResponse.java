package com.inspoworks.ats.api.almaha;


import com.fasterxml.jackson.annotation.JsonProperty;

public class LoginResponse {

    @JsonProperty("SessionId")
    private String sessionId;

    @JsonProperty("Version")
    private String version;

    @JsonProperty("SessionTimeout")
    private int sessionTimeout;

    public String getSessionId() { return sessionId; }
    public String getVersion() { return version; }
    public int getSessionTimeout() { return sessionTimeout; }
}
