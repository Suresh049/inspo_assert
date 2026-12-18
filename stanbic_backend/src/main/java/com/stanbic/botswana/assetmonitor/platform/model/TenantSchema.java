package com.stanbic.botswana.assetmonitor.platform.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tenant_schemas", schema = "public")
public class TenantSchema {

    @Id
    @Column(name = "org_id", length = 64)
    private String orgId;

    @Column(name = "schema_name", nullable = false, unique = true, length = 128)
    private String schemaName;

    @Column(name = "schema_status", nullable = false, length = 50)
    private String schemaStatus = "ACTIVE";

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
    }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getSchemaName() { return schemaName; }
    public void setSchemaName(String schemaName) { this.schemaName = schemaName; }

    public String getSchemaStatus() { return schemaStatus; }
    public void setSchemaStatus(String schemaStatus) { this.schemaStatus = schemaStatus; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
