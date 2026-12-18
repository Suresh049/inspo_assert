package com.stanbic.botswana.assetmonitor.platform.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "retention_policies")
public class RetentionPolicy {

    @Id
    @Column(length = 64)
    private String orgId;

    private int telemetryDays = 90;
    private int auditDays = 2555;
    private String updatedBy;
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    public void touchUpdatedAt() {
        if (updatedAt == null) {
            updatedAt = Instant.now();
        }
    }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public int getTelemetryDays() { return telemetryDays; }
    public void setTelemetryDays(int telemetryDays) { this.telemetryDays = telemetryDays; }

    public int getAuditDays() { return auditDays; }
    public void setAuditDays(int auditDays) { this.auditDays = auditDays; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
