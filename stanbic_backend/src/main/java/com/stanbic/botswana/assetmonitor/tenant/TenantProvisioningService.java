package com.stanbic.botswana.assetmonitor.tenant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TenantProvisioningService {

    private final OrganizationFeatureConfigRepository featureRepo;
    private final RetentionPolicyRepository retentionRepo;
    private final int defaultTelemetryDays;
    private final int defaultAuditDays;

    public TenantProvisioningService(
            OrganizationFeatureConfigRepository featureRepo,
            RetentionPolicyRepository retentionRepo,
            @Value("${app.retention.telemetry-days:90}") int defaultTelemetryDays,
            @Value("${app.retention.audit-days:2555}") int defaultAuditDays) {
        this.featureRepo = featureRepo;
        this.retentionRepo = retentionRepo;
        this.defaultTelemetryDays = defaultTelemetryDays;
        this.defaultAuditDays = defaultAuditDays;
    }

    public List<OrganizationFeatureConfig> provisionDefaultsForOrganization(String orgId, String plan, String actorEmail) {
        String normalizedPlan = normalizePlan(plan);
        List<OrganizationFeatureConfig> existing = featureRepo.findByOrgIdOrderByFeatureCodeAsc(orgId);
        if (existing.isEmpty()) {
            Map<String, Boolean> defaults = defaultFeaturesForPlan(normalizedPlan);
            List<OrganizationFeatureConfig> created = new ArrayList<>();
            Instant now = Instant.now();
            for (Map.Entry<String, Boolean> entry : defaults.entrySet()) {
                OrganizationFeatureConfig cfg = new OrganizationFeatureConfig();
                cfg.setOrgId(orgId);
                cfg.setFeatureCode(entry.getKey());
                cfg.setEnabled(entry.getValue());
                cfg.setConfigJson("{\"plan\":\"" + normalizedPlan + "\"}");
                cfg.setUpdatedAt(now);
                created.add(featureRepo.save(cfg));
            }
            existing = created;
        }

        if (!retentionRepo.existsById(orgId)) {
            RetentionPolicy policy = new RetentionPolicy();
            policy.setOrgId(orgId);
            policy.setTelemetryDays(telemetryDaysForPlan(normalizedPlan));
            policy.setAuditDays(auditDaysForPlan(normalizedPlan));
            policy.setUpdatedBy(actorEmail != null ? actorEmail : "system");
            policy.setUpdatedAt(Instant.now());
            retentionRepo.save(policy);
        }

        return existing;
    }

    public String normalizePlan(String plan) {
        if (plan == null || plan.isBlank()) {
            return "TRIAL";
        }
        String upper = plan.trim().toUpperCase();
        return switch (upper) {
            case "TRIAL", "STANDARD", "ENTERPRISE" -> upper;
            default -> "TRIAL";
        };
    }

    private Map<String, Boolean> defaultFeaturesForPlan(String plan) {
        Map<String, Boolean> features = new LinkedHashMap<>();
        boolean isStandardOrAbove = "STANDARD".equals(plan) || "ENTERPRISE".equals(plan);
        boolean isEnterprise = "ENTERPRISE".equals(plan);

        features.put("LIVE_MONITORING", true);
        features.put("RFID_BLE_TAGGING", true);
        features.put("BARCODE_GENERATOR", isStandardOrAbove);
        features.put("RECONCILIATION", isStandardOrAbove);
        features.put("LIFECYCLE_OPS", isStandardOrAbove);
        features.put("AUDIT_GOVERNANCE", isStandardOrAbove);
        features.put("PREMISES_GATE_GUARD", isEnterprise);
        features.put("MFA_ENFORCEMENT", false);
        return features;
    }

    private int telemetryDaysForPlan(String plan) {
        return switch (plan) {
            case "TRIAL" -> 30;
            case "ENTERPRISE" -> Math.max(defaultTelemetryDays, 365);
            default -> defaultTelemetryDays;
        };
    }

    private int auditDaysForPlan(String plan) {
        return switch (plan) {
            case "TRIAL" -> 365;
            case "STANDARD" -> 1095;
            default -> defaultAuditDays;
        };
    }
}
