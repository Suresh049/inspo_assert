package com.stanbic.botswana.assetmonitor.platform.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "login_history", indexes = {
        @Index(name = "idx_login_history_org_created", columnList = "orgId,createdAt"),
        @Index(name = "idx_login_history_email_created", columnList = "email,createdAt")
})
public class LoginHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    @Column(length = 64)
    private String orgId;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false, length = 32)
    private String eventType; // LOGIN_SUCCESS, LOGIN_FAILED, LOGOUT, TOKEN_REFRESH, MFA_CHALLENGE, LOCKED_OUT

    @Column(length = 64)
    private String ipAddress;

    @Column(length = 512)
    private String userAgent;

    @Column(length = 256)
    private String failureReason;

    @Column(nullable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
