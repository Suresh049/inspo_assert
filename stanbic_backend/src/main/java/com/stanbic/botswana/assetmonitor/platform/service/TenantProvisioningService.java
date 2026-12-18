package com.stanbic.botswana.assetmonitor.platform.service;

import com.stanbic.botswana.assetmonitor.platform.model.OrganizationFeatureConfig;
import com.stanbic.botswana.assetmonitor.platform.model.RetentionPolicy;
import com.stanbic.botswana.assetmonitor.platform.model.TenantSchema;
import com.stanbic.botswana.assetmonitor.platform.repository.OrganizationFeatureConfigRepository;
import com.stanbic.botswana.assetmonitor.platform.repository.RetentionPolicyRepository;
import com.stanbic.botswana.assetmonitor.platform.repository.TenantSchemaRepository;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TenantProvisioningService {

    private static final Logger log = LoggerFactory.getLogger(TenantProvisioningService.class);

    private final OrganizationFeatureConfigRepository featureRepo;
    private final RetentionPolicyRepository retentionRepo;
    private final TenantSchemaRepository tenantSchemaRepo;
    private final Flyway tenantFlyway;
    private final JdbcTemplate jdbcTemplate;
    private final int defaultTelemetryDays;
    private final int defaultAuditDays;

    public TenantProvisioningService(
            OrganizationFeatureConfigRepository featureRepo,
            RetentionPolicyRepository retentionRepo,
            TenantSchemaRepository tenantSchemaRepo,
            @Qualifier("tenantFlyway") Flyway tenantFlyway,
            JdbcTemplate jdbcTemplate,
            @Value("${app.retention.telemetry-days:90}") int defaultTelemetryDays,
            @Value("${app.retention.audit-days:2555}") int defaultAuditDays) {
        this.featureRepo = featureRepo;
        this.retentionRepo = retentionRepo;
        this.tenantSchemaRepo = tenantSchemaRepo;
        this.tenantFlyway = tenantFlyway;
        this.jdbcTemplate = jdbcTemplate;
        this.defaultTelemetryDays = defaultTelemetryDays;
        this.defaultAuditDays = defaultAuditDays;
    }

    public List<OrganizationFeatureConfig> provisionDefaultsForOrganization(String orgId, String plan, String actorEmail) {
        String normalizedPlan = normalizePlan(plan);
        ensureTenantSchemaAndTables(orgId, normalizedPlan);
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
    private void ensureTenantSchemaAndTables(String orgId, String plan) {
        String schemaName = toSafeSchemaName(orgId);
        try {
            jdbcTemplate.execute("CREATE SCHEMA IF NOT EXISTS " + schemaName);

            Flyway.configure()
                    .configuration(tenantFlyway.getConfiguration())
                    .schemas(schemaName)
                    .defaultSchema(schemaName)
                    .createSchemas(true)
                    .load()
                    .migrate();

            TenantSchema ts = tenantSchemaRepo.findById(orgId).orElseGet(TenantSchema::new);
            ts.setOrgId(orgId);
            ts.setSchemaName(schemaName);
            ts.setSchemaStatus("ACTIVE");
            ts.setActive(true);
            tenantSchemaRepo.save(ts);

            log.info("Provisioned & Flyway-migrated tenant schema '{}' for orgId={}", schemaName, orgId);
        } catch (Exception ex) {
            log.warn("Could not provision dedicated schema '{}' (non-PostgreSQL or restricted): {}", schemaName, ex.getMessage());
        }
    }

    public String toSafeSchemaName(String orgId) {
        String sanitized = (orgId == null ? "default" : orgId)
                .toLowerCase()
                .replaceAll("[^a-z0-9_]", "_");
        return "tenant_" + sanitized;
    }
}
