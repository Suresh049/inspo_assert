package com.stanbic.botswana.assetmonitor.model;

import com.stanbic.botswana.assetmonitor.tenant.TenantContext;
import jakarta.persistence.*;

@Entity
@Table(name = "alert_rules", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"org_id", "rule_type"})
})
public class AlertRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "org_id", length = 64)
    private String orgId = "ORG-STANBIC-BW";

    @Column(name = "rule_type", nullable = false)
    private String ruleType; // UNAUTHORISED_MOVEMENT, PREMISES_REMOVAL, MISSING_ASSET, SIGNAL_LOSS

    @Column(nullable = false)
    private String name;

    private String description;
    private String severity; // CRITICAL, HIGH, MEDIUM, LOW
    private boolean enabled;
    private Integer thresholdSeconds; // e.g., signal loss timeout in seconds
    private boolean notifySecurityDesk;
    private boolean notifyCustodian;

    @PrePersist
    public void prePersistTenant() {
        if (orgId == null || orgId.isBlank()) {
            orgId = TenantContext.getCurrentTenant();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Integer getThresholdSeconds() { return thresholdSeconds; }
    public void setThresholdSeconds(Integer thresholdSeconds) { this.thresholdSeconds = thresholdSeconds; }

    public boolean isNotifySecurityDesk() { return notifySecurityDesk; }
    public void setNotifySecurityDesk(boolean notifySecurityDesk) { this.notifySecurityDesk = notifySecurityDesk; }

    public boolean isNotifyCustodian() { return notifyCustodian; }
    public void setNotifyCustodian(boolean notifyCustodian) { this.notifyCustodian = notifyCustodian; }
}
