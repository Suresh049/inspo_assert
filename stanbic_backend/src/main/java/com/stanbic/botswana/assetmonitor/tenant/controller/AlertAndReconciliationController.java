package com.stanbic.botswana.assetmonitor.tenant.controller;

import com.stanbic.botswana.assetmonitor.tenant.model.AlertRule;
import com.stanbic.botswana.assetmonitor.tenant.repository.AlertRuleRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.AssetAlert;
import com.stanbic.botswana.assetmonitor.tenant.repository.AssetAlertRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.AuditTrailEvent;
import com.stanbic.botswana.assetmonitor.tenant.repository.AuditTrailEventRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.FixedAsset;
import com.stanbic.botswana.assetmonitor.tenant.repository.FixedAssetRepository;
import com.stanbic.botswana.assetmonitor.tenant.service.LiveMonitoringService;
import com.stanbic.botswana.assetmonitor.tenant.model.LocationZone;
import com.stanbic.botswana.assetmonitor.tenant.repository.LocationZoneRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.MovementApproval;
import com.stanbic.botswana.assetmonitor.tenant.repository.MovementApprovalRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.ReconciliationException;
import com.stanbic.botswana.assetmonitor.tenant.repository.ReconciliationExceptionRepository;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class AlertAndReconciliationController {

    private final AssetAlertRepository alertRepo;
    private final AlertRuleRepository ruleRepo;
    private final MovementApprovalRepository approvalRepo;
    private final ReconciliationExceptionRepository reconRepo;
    private final AuditTrailEventRepository auditRepo;
    private final FixedAssetRepository assetRepo;
    private final LocationZoneRepository zoneRepo;
    private final LiveMonitoringService monitoringService;

    public AlertAndReconciliationController(
            AssetAlertRepository alertRepo,
            AlertRuleRepository ruleRepo,
            MovementApprovalRepository approvalRepo,
            ReconciliationExceptionRepository reconRepo,
            AuditTrailEventRepository auditRepo,
            FixedAssetRepository assetRepo,
            LocationZoneRepository zoneRepo,
            LiveMonitoringService monitoringService) {
        this.alertRepo = alertRepo;
        this.ruleRepo = ruleRepo;
        this.approvalRepo = approvalRepo;
        this.reconRepo = reconRepo;
        this.auditRepo = auditRepo;
        this.assetRepo = assetRepo;
        this.zoneRepo = zoneRepo;
        this.monitoringService = monitoringService;
    }

    @GetMapping("/alerts")
    public List<AssetAlert> getAlerts(@RequestParam(required = false) String status) {
        String orgId = TenantContext.getCurrentTenant();
        if (status != null && !status.isBlank()) {
            return alertRepo.findByStatusForTenantOrderByTriggeredAtDesc(status, orgId);
        }
        return alertRepo.findAllForTenantOrderByTriggeredAtDesc(orgId);
    }

    @PatchMapping("/alerts/{id}/status")
    public AssetAlert updateAlertStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String status = body.getOrDefault("status", "ACKNOWLEDGED");
        String resolvedBy = body.getOrDefault("resolvedBy", "Security Ops");
        String notes = body.getOrDefault("resolutionNotes", "");
        return monitoringService.updateAlertStatus(id, status, resolvedBy, notes);
    }

    @GetMapping("/alert-rules")
    public List<AlertRule> getRules() {
        String orgId = TenantContext.getCurrentTenant();
        monitoringService.ensureStarterZonesAndRules(orgId);
        return ruleRepo.findAllForTenant(orgId);
    }

    @PutMapping("/alert-rules/{id}")
    public AlertRule updateRule(@PathVariable Long id, @RequestBody AlertRule updated) {
        AlertRule rule = ruleRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rule not found: " + id));
        monitoringService.verifyTenantAccess(rule.getOrgId());
        rule.setEnabled(updated.isEnabled());
        rule.setSeverity(updated.getSeverity());
        rule.setThresholdSeconds(updated.getThresholdSeconds());
        rule.setNotifySecurityDesk(updated.isNotifySecurityDesk());
        rule.setNotifyCustodian(updated.isNotifyCustodian());
        return ruleRepo.save(rule);
    }

    @GetMapping("/approvals")
    public List<MovementApproval> getApprovals() {
        return approvalRepo.findAllForTenant(TenantContext.getCurrentTenant());
    }

    @PostMapping("/approvals")
    public MovementApproval createApproval(@RequestBody Map<String, Object> body) {
        Long assetId = Long.valueOf(body.get("assetId").toString());
        Long toZoneId = Long.valueOf(body.get("toZoneId").toString());
        FixedAsset asset = assetRepo.findById(assetId).orElseThrow();
        LocationZone toZone = zoneRepo.findById(toZoneId).orElseThrow();
        monitoringService.verifyTenantAccess(asset.getOrgId());
        monitoringService.verifyTenantAccess(toZone.getOrgId());

        MovementApproval pass = new MovementApproval();
        pass.setOrgId(TenantContext.getCurrentTenant());
        pass.setPassNumber("GP-SBB-" + (1000 + new Random().nextInt(9000)));
        pass.setAsset(asset);
        pass.setFromZone(asset.getObservedZone() != null ? asset.getObservedZone() : asset.getRecordedZone());
        pass.setToZone(toZone);
        pass.setApprovedBy(Objects.toString(body.get("approvedBy"), "Facilities Manager"));
        pass.setReason(Objects.toString(body.get("reason"), "Authorised Operational Transfer"));
        pass.setValidFrom(java.time.Instant.now());
        pass.setValidUntil(java.time.Instant.now().plus(24, java.time.temporal.ChronoUnit.HOURS));
        pass.setActive(true);
        return approvalRepo.save(pass);
    }

    @GetMapping("/reconciliation")
    public List<ReconciliationException> getReconciliation() {
        return reconRepo.findAllForTenantOrderByDetectedAtDesc(TenantContext.getCurrentTenant());
    }

    @PostMapping("/reconciliation/run")
    public List<ReconciliationException> runReconciliation() {
        return monitoringService.runReconciliation();
    }

    @PatchMapping("/reconciliation/{id}/resolve")
    public ReconciliationException resolveReconciliation(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String action = body.getOrDefault("resolutionAction", "UPDATE_REGISTER");
        String investigator = body.getOrDefault("investigator", "Audit Officer");
        String notes = body.getOrDefault("resolutionNotes", "");
        return monitoringService.resolveReconciliation(id, action, investigator, notes);
    }

    @GetMapping("/audit-trail")
    public List<AuditTrailEvent> getAuditTrail(@RequestParam(required = false) String assetTag) {
        String orgId = TenantContext.getCurrentTenant();
        if (assetTag != null && !assetTag.isBlank()) {
            return auditRepo.findByAssetTagForTenantOrderByOccurredAtDesc(assetTag, orgId);
        }
        return auditRepo.findTop200ForTenantOrderByOccurredAtDesc(orgId);
    }

    @GetMapping("/reports/governance")
    public Map<String, Object> getGovernanceReport() {
        String orgId = TenantContext.getCurrentTenant();
        List<FixedAsset> assets = assetRepo.findAllForTenant(orgId);
        List<AssetAlert> alerts = alertRepo.findAllForTenantOrderByTriggeredAtDesc(orgId);
        List<ReconciliationException> exceptions = reconRepo.findAllForTenantOrderByDetectedAtDesc(orgId);

        Map<String, Long> alertsByType = alerts.stream()
                .collect(Collectors.groupingBy(AssetAlert::getAlertType, Collectors.counting()));
        Map<String, Long> assetsByTrackingStatus = assets.stream()
                .collect(Collectors.groupingBy(FixedAsset::getTrackingStatus, Collectors.counting()));

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("generatedAt", java.time.Instant.now().toString());
        report.put("totalAssets", assets.size());
        report.put("verifiedInPlace", assetsByTrackingStatus.getOrDefault("IN_PLACE", 0L));
        report.put("totalAlerts", alerts.size());
        report.put("resolvedAlerts", alerts.stream().filter(a -> "RESOLVED".equals(a.getStatus())).count());
        report.put("totalExceptions", exceptions.size());
        report.put("resolvedExceptions", exceptions.stream().filter(e -> "RESOLVED".equals(e.getStatus())).count());
        report.put("alertsByType", alertsByType);
        report.put("assetsByTrackingStatus", assetsByTrackingStatus);
        return report;
    }
}
