package com.stanbic.botswana.assetmonitor.tenant.model;

import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;

public class AlertRule {

    private Long id;

    private String orgId = "ORG-STANBIC-BW";

    private String ruleType; // UNAUTHORISED_MOVEMENT, PREMISES_REMOVAL, MISSING_ASSET, SIGNAL_LOSS

    private String name;

    private String description;
    private String severity; // CRITICAL, HIGH, MEDIUM, LOW
    private boolean enabled;
    private Integer thresholdSeconds; // e.g., signal loss timeout in seconds
    private boolean notifySecurityDesk;
    private boolean notifyCustodian;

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
