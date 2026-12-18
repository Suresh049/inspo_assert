package com.stanbic.botswana.assetmonitor.tenant.service;

import com.stanbic.botswana.assetmonitor.tenant.model.AlertRule;
import com.stanbic.botswana.assetmonitor.tenant.repository.AlertRuleRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.AssetAlert;
import com.stanbic.botswana.assetmonitor.tenant.repository.AssetAlertRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.AuditTrailEvent;
import com.stanbic.botswana.assetmonitor.tenant.repository.AuditTrailEventRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.FixedAsset;
import com.stanbic.botswana.assetmonitor.tenant.repository.FixedAssetRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.LocationZone;
import com.stanbic.botswana.assetmonitor.tenant.repository.LocationZoneRepository;
import com.stanbic.botswana.assetmonitor.tenant.repository.MovementApprovalRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.ReaderGateway;
import com.stanbic.botswana.assetmonitor.tenant.repository.ReaderGatewayRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.ReconciliationException;
import com.stanbic.botswana.assetmonitor.tenant.repository.ReconciliationExceptionRepository;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import com.stanbic.botswana.assetmonitor.platform.repository.TenantOrganizationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LiveMonitoringService {

    private final FixedAssetRepository assetRepo;
    private final LocationZoneRepository zoneRepo;
    private final ReaderGatewayRepository readerRepo;
    private final AlertRuleRepository ruleRepo;
    private final AssetAlertRepository alertRepo;
    private final MovementApprovalRepository approvalRepo;
    private final ReconciliationExceptionRepository reconRepo;
    private final AuditTrailEventRepository auditRepo;
    private final TenantOrganizationRepository tenantRepo;
    private final SimpMessagingTemplate messagingTemplate;
    private final TransactionTemplate requiresNewTx;
    private final ConcurrentHashMap<String, Object> tenantInitLocks = new ConcurrentHashMap<>();

    @Value("${app.simulator.enabled:true}")
    private boolean simulatorEnabled;

    private final Random random = new Random();

    public LiveMonitoringService(
            FixedAssetRepository assetRepo,
            LocationZoneRepository zoneRepo,
            ReaderGatewayRepository readerRepo,
            AlertRuleRepository ruleRepo,
            AssetAlertRepository alertRepo,
            MovementApprovalRepository approvalRepo,
            ReconciliationExceptionRepository reconRepo,
            AuditTrailEventRepository auditRepo,
            TenantOrganizationRepository tenantRepo,
            SimpMessagingTemplate messagingTemplate,
            PlatformTransactionManager transactionManager) {
        this.assetRepo = assetRepo;
        this.zoneRepo = zoneRepo;
        this.readerRepo = readerRepo;
        this.ruleRepo = ruleRepo;
        this.alertRepo = alertRepo;
        this.approvalRepo = approvalRepo;
        this.reconRepo = reconRepo;
        this.auditRepo = auditRepo;
        this.tenantRepo = tenantRepo;
        this.messagingTemplate = messagingTemplate;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void ensureStarterZonesAndRules(String orgId) {
        if (orgId == null || orgId.isBlank() || TenantContext.DEFAULT_TENANT.equals(orgId)) {
            return;
        }
        Object lock = tenantInitLocks.computeIfAbsent(orgId, k -> new Object());
        synchronized (lock) {
            try {
                requiresNewTx.executeWithoutResult(status -> {
                    if (!tenantRepo.existsById(orgId)) {
                        return;
                    }
                    if (zoneRepo.countForTenant(orgId) == 0) {
                        LocationZone mainHall = starterZone(orgId, "HQ-GF-MAIN", "Main Operations Building", "Ground Floor", "Main Reception & Operations", false, false, false);
                        LocationZone serverRoom = starterZone(orgId, "HQ-L1-IT", "Main Operations Building", "Level 1", "IT & Server Room", false, true, false);
                        LocationZone exitGate = starterZone(orgId, "HQ-EXT-GATE", "Main Operations Building", "Perimeter", "Main Security Exit Gate", true, true, false);
                        zoneRepo.saveAll(List.of(mainHall, serverRoom, exitGate));
                    }
                    if (ruleRepo.findAllForTenant(orgId).isEmpty()) {
                        ruleRepo.saveAll(List.of(
                                starterRule(orgId, "UNAUTHORISED_MOVEMENT", "Unauthorised Asset Movement", "Trigger when an asset moves between zones without an approved movement pass.", "CRITICAL", true, 0),
                                starterRule(orgId, "PREMISES_REMOVAL", "Removal from Designated Premises", "Trigger when an asset crosses an exit gate or external perimeter without clearance.", "CRITICAL", true, 0),
                                starterRule(orgId, "MISSING_ASSET", "Missing Asset Detection", "Trigger when an asset has not been seen for longer than the verification window.", "HIGH", true, 86400),
                                starterRule(orgId, "SIGNAL_LOSS", "Tracking Signal Loss", "Trigger when a BLE/RFID tag heartbeat times out.", "MEDIUM", true, 1800)
                        ));
                    }
                });
            } catch (DataIntegrityViolationException ignored) {
                // Concurrent initialization already seeded starter zones/rules for this tenant
            }
        }
    }

    @Transactional
    public Map<String, Object> ingestTagRead(String tagIdentifier, String readerCode, Integer rssi, String actor) {
        String currentTenant = TenantContext.getCurrentTenant();
        FixedAsset asset = findAssetByAnyTag(tagIdentifier, currentTenant)
                .orElseThrow(() -> new IllegalArgumentException("Unknown tag identifier: " + tagIdentifier));
        String effectiveOrgId = normalizeOrgId(asset.getOrgId());

        ReaderGateway reader = readerRepo.findByReaderCodeForTenant(readerCode, effectiveOrgId)
                .or(() -> readerRepo.findByReaderCode(readerCode))
                .orElseThrow(() -> new IllegalArgumentException("Unknown reader gateway: " + readerCode));

        Instant now = Instant.now();
        reader.setLastHeartbeatAt(now);
        reader.setStatus("ONLINE");
        readerRepo.save(reader);

        LocationZone previousZone = asset.getObservedZone();
        LocationZone newZone = reader.getZone();

        asset.setLastReaderCode(reader.getReaderCode());
        asset.setLastRssi(rssi != null ? rssi : -55);
        asset.setLastSeenAt(now);
        asset.setSignalStatus((rssi != null && rssi < -80) ? "WEAK" : "ONLINE");

        boolean moved = previousZone == null || !Objects.equals(previousZone.getId(), newZone.getId());
        String fromLoc = previousZone != null ? previousZone.getFullLocation() : "Unassigned";
        String toLoc = newZone.getFullLocation();

        if (moved) {
            asset.setObservedZone(newZone);
            boolean approved = isMovementApproved(asset, newZone);

            if (newZone.isExternalPremises() || newZone.isExitGate()) {
                if (!approved) {
                    asset.setTrackingStatus("REMOVED_FROM_PREMISES");
                    triggerAlert(asset, "PREMISES_REMOVAL", fromLoc, toLoc,
                            "Asset " + asset.getAssetTag() + " detected at " + toLoc + " without gate pass.");
                } else {
                    asset.setTrackingStatus("IN_TRANSIT");
                }
            } else if (asset.getRecordedZone() != null && Objects.equals(asset.getRecordedZone().getId(), newZone.getId())) {
                asset.setTrackingStatus("IN_PLACE");
            } else if (approved) {
                asset.setTrackingStatus("IN_TRANSIT");
            } else {
                asset.setTrackingStatus("UNAUTHORISED_MOVE");
                triggerAlert(asset, "UNAUTHORISED_MOVEMENT", fromLoc, toLoc,
                        "Unauthorised movement of " + asset.getAssetTag() + " from " + fromLoc + " to " + toLoc);
            }

            recordAuditForTenant(effectiveOrgId, "LOCATION_CHANGE", asset.getAssetTag(), asset.getAssetName(),
                    fromLoc, toLoc, actor != null ? actor : reader.getReaderCode(),
                    "IN_PLACE".equals(asset.getTrackingStatus()) ? "INFO" : "WARNING",
                    "Detected by " + reader.getName() + " (RSSI " + asset.getLastRssi() + " dBm)");

            if (asset.getRecordedZone() != null && !Objects.equals(asset.getRecordedZone().getId(), newZone.getId())) {
                flagReconciliationIfNeeded(asset, "LOCATION_MISMATCH");
            }
        } else {
            if (asset.getRecordedZone() != null && Objects.equals(asset.getRecordedZone().getId(), newZone.getId())) {
                asset.setTrackingStatus("IN_PLACE");
            }
        }

        assetRepo.save(asset);
        broadcastLiveEvent("TELEMETRY", asset.getAssetTag() + " @ " + toLoc, asset);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("asset", asset);
        result.put("moved", moved);
        result.put("timestamp", now);
        return result;
    }

    @Transactional
    public void simulateScenario(String scenario, String assetTag) {
        String orgId = TenantContext.getCurrentTenant();
        List<FixedAsset> assets = assetRepo.findAllForTenant(orgId);
        if (assets.isEmpty()) return;

        FixedAsset target = (assetTag != null && !assetTag.isBlank())
                ? assetRepo.findByAssetTagForTenant(assetTag, orgId).orElse(assets.get(0))
                : assets.get(random.nextInt(assets.size()));

        List<ReaderGateway> readers = readerRepo.findAllForTenant(orgId);

        switch (scenario) {
            case "UNAUTHORISED_MOVE" -> {
                if (readers.isEmpty()) {
                    throw new IllegalArgumentException("No reader gateways configured for tenant " + orgId);
                }
                ReaderGateway alt = readers.stream()
                        .filter(r -> !r.getZone().isExternalPremises() && !r.getZone().isExitGate())
                        .filter(r -> target.getObservedZone() == null || !Objects.equals(r.getZone().getId(), target.getObservedZone().getId()))
                        .findFirst().orElse(readers.get(0));
                ingestTagRead(target.getAssetTag(), alt.getReaderCode(), -58, "SIMULATOR");
            }
            case "PREMISES_REMOVAL" -> {
                if (readers.isEmpty()) {
                    throw new IllegalArgumentException("No reader gateways configured for tenant " + orgId);
                }
                ReaderGateway exitReader = readers.stream()
                        .filter(r -> r.getZone().isExitGate() || r.getZone().isExternalPremises())
                        .findFirst().orElse(readers.get(0));
                ingestTagRead(target.getAssetTag(), exitReader.getReaderCode(), -62, "SIMULATOR");
            }
            case "SIGNAL_LOSS" -> {
                target.setSignalStatus("SIGNAL_LOST");
                target.setLastSeenAt(Instant.now().minusSeconds(3600));
                assetRepo.save(target);
                String loc = target.getObservedZone() != null ? target.getObservedZone().getFullLocation() : "Unknown";
                triggerAlert(target, "SIGNAL_LOSS", loc, loc,
                        "Tracking signal lost for " + target.getAssetTag() + " (" + target.getAssetName() + ")");
                flagReconciliationIfNeeded(target, "SIGNAL_TIMEOUT");
                broadcastLiveEvent("SIGNAL_LOSS", "Signal lost for " + target.getAssetTag(), target);
            }
            case "MISSING_ASSET" -> {
                target.setSignalStatus("SIGNAL_LOST");
                target.setTrackingStatus("MISSING");
                target.setLastSeenAt(Instant.now().minusSeconds(86400));
                assetRepo.save(target);
                String loc = target.getObservedZone() != null ? target.getObservedZone().getFullLocation() : "Unknown";
                triggerAlert(target, "MISSING_ASSET", loc, "Not Detected",
                        "Asset " + target.getAssetTag() + " missing beyond verification threshold.");
                flagReconciliationIfNeeded(target, "SIGNAL_TIMEOUT");
                broadcastLiveEvent("MISSING_ASSET", "Asset marked MISSING: " + target.getAssetTag(), target);
            }
            case "RESTORE_IN_PLACE" -> {
                if (readers.isEmpty()) {
                    throw new IllegalArgumentException("No reader gateways configured for tenant " + orgId);
                }
                LocationZone home = target.getRecordedZone();
                if (home != null) {
                    ReaderGateway homeReader = readers.stream()
                            .filter(r -> Objects.equals(r.getZone().getId(), home.getId()))
                            .findFirst().orElse(readers.get(0));
                    ingestTagRead(target.getAssetTag(), homeReader.getReaderCode(), -49, "SIMULATOR");
                }
            }
            default -> throw new IllegalArgumentException("Unknown scenario: " + scenario);
        }
    }

    @Scheduled(fixedDelayString = "${app.simulator.interval-ms:12000}")
    @Transactional
    public void scheduledHeartbeatAndCheck() {
        if (!simulatorEnabled) return;
        String orgId = TenantContext.getCurrentTenant();
        if (!tenantRepo.existsById(orgId)) return;
        List<FixedAsset> assets = assetRepo.findAllForTenant(orgId);
        List<ReaderGateway> readers = readerRepo.findAllForTenant(orgId);
        if (assets.isEmpty() || readers.isEmpty()) return;

        // Refresh a random in-place asset's heartbeat so live dashboard stays dynamic
        FixedAsset sample = assets.get(random.nextInt(assets.size()));
        if ("ONLINE".equals(sample.getSignalStatus()) && sample.getObservedZone() != null) {
            readers.stream()
                    .filter(r -> Objects.equals(r.getZone().getId(), sample.getObservedZone().getId()))
                    .findFirst()
                    .ifPresent(r -> {
                        sample.setLastSeenAt(Instant.now());
                        sample.setLastRssi(-45 - random.nextInt(25));
                        assetRepo.save(sample);
                        broadcastLiveEvent("HEARTBEAT", sample.getAssetTag() + " heartbeat OK", sample);
                    });
        }

        // Check signal loss rules
        ruleRepo.findByRuleTypeForTenant("SIGNAL_LOSS", orgId).ifPresent(rule -> {
            if (!rule.isEnabled() || rule.getThresholdSeconds() == null) return;
            Instant cutoff = Instant.now().minusSeconds(rule.getThresholdSeconds());
            for (FixedAsset a : assets) {
                if (!"BARCODE_ONLY".equals(a.getTagType())
                        && a.getLastSeenAt() != null
                        && a.getLastSeenAt().isBefore(cutoff)
                        && !"SIGNAL_LOST".equals(a.getSignalStatus())) {
                    a.setSignalStatus("SIGNAL_LOST");
                    assetRepo.save(a);
                    String loc = a.getObservedZone() != null ? a.getObservedZone().getFullLocation() : "Unknown";
                    triggerAlert(a, "SIGNAL_LOSS", loc, loc,
                            "Automatic signal-loss timeout (" + rule.getThresholdSeconds() + "s) for " + a.getAssetTag());
                }
            }
        });
    }

    @Transactional
    public List<ReconciliationException> runReconciliation() {
        String orgId = TenantContext.getCurrentTenant();
        List<FixedAsset> assets = assetRepo.findAllForTenant(orgId);
        List<ReconciliationException> created = new ArrayList<>();
        for (FixedAsset a : assets) {
            if (a.getRecordedZone() != null && a.getObservedZone() != null
                    && !Objects.equals(a.getRecordedZone().getId(), a.getObservedZone().getId())) {
                ReconciliationException ex = flagReconciliationIfNeeded(a, "LOCATION_MISMATCH");
                if (ex != null) created.add(ex);
            } else if ("SIGNAL_LOST".equals(a.getSignalStatus()) || "MISSING".equals(a.getTrackingStatus())) {
                ReconciliationException ex = flagReconciliationIfNeeded(a, "SIGNAL_TIMEOUT");
                if (ex != null) created.add(ex);
            }
        }
        return created;
    }

    @Transactional
    public ReconciliationException resolveReconciliation(Long id, String action, String investigator, String notes) {
        ReconciliationException ex = reconRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Exception not found: " + id));
        verifyTenantAccess(ex.getOrgId());

        ex.setStatus("RESOLVED");
        ex.setResolvedAt(Instant.now());
        ex.setInvestigator(investigator);
        ex.setResolutionAction(action);
        ex.setResolutionNotes(notes);

        FixedAsset asset = ex.getAsset();
        if ("UPDATE_REGISTER".equals(action) && asset.getObservedZone() != null) {
            asset.setRecordedZone(asset.getObservedZone());
            asset.setTrackingStatus("IN_PLACE");
            assetRepo.save(asset);
        } else if ("RETURN_ASSET".equals(action) && asset.getRecordedZone() != null) {
            asset.setObservedZone(asset.getRecordedZone());
            asset.setTrackingStatus("IN_PLACE");
            asset.setSignalStatus("ONLINE");
            asset.setLastSeenAt(Instant.now());
            assetRepo.save(asset);
        }

        recordAuditForTenant(normalizeOrgId(ex.getOrgId()), "RECONCILIATION_RESOLVED", asset.getAssetTag(), asset.getAssetName(),
                ex.getObservedLocation(), ex.getRecordedLocation(), investigator, "INFO",
                "Resolved with action " + action + ": " + notes);

        ReconciliationException saved = reconRepo.save(ex);
        broadcastLiveEvent("RECONCILIATION_RESOLVED", "Exception resolved for " + asset.getAssetTag(), asset);
        return saved;
    }

    @Transactional
    public AssetAlert updateAlertStatus(Long id, String status, String resolvedBy, String notes) {
        AssetAlert alert = alertRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found: " + id));
        verifyTenantAccess(alert.getOrgId());

        alert.setStatus(status);
        if ("RESOLVED".equals(status)) {
            alert.setResolvedAt(Instant.now());
            alert.setResolvedBy(resolvedBy);
            alert.setResolutionNotes(notes);
            recordAuditForTenant(normalizeOrgId(alert.getOrgId()), "ALERT_RESOLVED", alert.getAsset().getAssetTag(), alert.getAsset().getAssetName(),
                    alert.getFromLocation(), alert.getToLocation(), resolvedBy, "INFO",
                    "Alert " + alert.getAlertType() + " resolved: " + notes);
        }
        AssetAlert saved = alertRepo.save(alert);
        broadcastLiveEvent("ALERT_UPDATED", alert.getAlertType() + " -> " + status, alert);
        return saved;
    }

    public void verifyTenantAccess(String entityOrgId) {
        String current = TenantContext.getCurrentTenant();
        String normalizedEntity = normalizeOrgId(entityOrgId);
        if (!Objects.equals(current, normalizedEntity)) {
            throw new AccessDeniedException("Resource belongs to a different tenant organization");
        }
    }

    private String normalizeOrgId(String orgId) {
        return (orgId == null || orgId.isBlank()) ? TenantContext.DEFAULT_TENANT : orgId;
    }

    private Optional<FixedAsset> findAssetByAnyTag(String tag, String currentTenant) {
        Optional<FixedAsset> scoped = assetRepo.findByAssetTagForTenant(tag, currentTenant)
                .or(() -> assetRepo.findByRfidEpcForTenant(tag, currentTenant))
                .or(() -> assetRepo.findByBleBeaconMacForTenant(tag, currentTenant));
        if (scoped.isPresent()) {
            return scoped;
        }
        if (TenantContext.DEFAULT_TENANT.equals(currentTenant)) {
            return assetRepo.findByAssetTag(tag)
                    .or(() -> assetRepo.findByRfidEpc(tag))
                    .or(() -> assetRepo.findByBleBeaconMac(tag));
        }
        return Optional.empty();
    }

    private boolean isMovementApproved(FixedAsset asset, LocationZone destination) {
        Instant now = Instant.now();
        return approvalRepo.findByAssetIdAndActiveTrue(asset.getId()).stream()
                .anyMatch(p -> Objects.equals(p.getToZone().getId(), destination.getId())
                        && (p.getValidFrom() == null || !now.isBefore(p.getValidFrom()))
                        && (p.getValidUntil() == null || !now.isAfter(p.getValidUntil())));
    }

    private void triggerAlert(FixedAsset asset, String alertType, String fromLoc, String toLoc, String message) {
        String orgId = normalizeOrgId(asset.getOrgId());
        AlertRule rule = ruleRepo.findByRuleTypeForTenant(alertType, orgId).orElse(null);
        if (rule != null && !rule.isEnabled()) return;
        if (alertRepo.existsByAssetIdAndAlertTypeAndStatusNot(asset.getId(), alertType, "RESOLVED")) {
            return;
        }
        AssetAlert alert = new AssetAlert();
        alert.setOrgId(orgId);
        alert.setAlertType(alertType);
        alert.setSeverity(rule != null ? rule.getSeverity() : "HIGH");
        alert.setAsset(asset);
        alert.setFromLocation(fromLoc);
        alert.setToLocation(toLoc);
        alert.setMessage(message);
        alert.setStatus("OPEN");
        alert.setTriggeredAt(Instant.now());
        alertRepo.save(alert);

        recordAuditForTenant(orgId, "ALERT_TRIGGERED", asset.getAssetTag(), asset.getAssetName(),
                fromLoc, toLoc, "ALERT_ENGINE", alert.getSeverity(), message);
        broadcastLiveEvent("ALERT_TRIGGERED", message, alert);
    }

    private ReconciliationException flagReconciliationIfNeeded(FixedAsset asset, String exceptionType) {
        if (reconRepo.existsByAssetIdAndStatusNot(asset.getId(), "RESOLVED")) {
            return null;
        }
        String orgId = normalizeOrgId(asset.getOrgId());
        ReconciliationException ex = new ReconciliationException();
        ex.setOrgId(orgId);
        ex.setAsset(asset);
        ex.setExceptionType(exceptionType);
        ex.setRecordedLocation(asset.getRecordedZone() != null ? asset.getRecordedZone().getFullLocation() : "Unassigned");
        ex.setObservedLocation(asset.getObservedZone() != null ? asset.getObservedZone().getFullLocation() : "Unknown");
        ex.setRecordedCustodian(asset.getCustodian());
        ex.setRecordedDepartment(asset.getDepartment());
        ex.setStatus("OPEN");
        ex.setDetectedAt(Instant.now());
        ReconciliationException saved = reconRepo.save(ex);

        recordAuditForTenant(orgId, "RECONCILIATION_FLAGGED", asset.getAssetTag(), asset.getAssetName(),
                ex.getRecordedLocation(), ex.getObservedLocation(), "RECONCILIATION_ENGINE", "WARNING",
                "Flagged " + exceptionType + " for custodian " + asset.getCustodian());
        return saved;
    }

    public void recordAudit(String eventType, String assetTag, String assetName,
                            String fromLoc, String toLoc, String actor, String severity, String details) {
        recordAuditForTenant(TenantContext.getCurrentTenant(), eventType, assetTag, assetName,
                fromLoc, toLoc, actor, severity, details);
    }

    public void recordAuditForTenant(String orgId, String eventType, String assetTag, String assetName,
                                     String fromLoc, String toLoc, String actor, String severity, String details) {
        AuditTrailEvent ev = new AuditTrailEvent();
        ev.setOrgId(normalizeOrgId(orgId));
        ev.setOccurredAt(Instant.now());
        ev.setEventType(eventType);
        ev.setAssetTag(assetTag);
        ev.setAssetName(assetName);
        ev.setFromLocation(fromLoc);
        ev.setToLocation(toLoc);
        ev.setActor(actor);
        ev.setSeverity(severity);
        ev.setDetails(details);
        auditRepo.save(ev);
    }

    private LocationZone starterZone(String orgId, String code, String building, String floor, String area,
                                     boolean exitGate, boolean restricted, boolean external) {
        LocationZone z = new LocationZone();
        z.setOrgId(orgId);
        z.setZoneCode(code);
        z.setBuildingName(building);
        z.setFloorName(floor);
        z.setAreaName(area);
        z.setExitGate(exitGate);
        z.setRestricted(restricted);
        z.setExternalPremises(external);
        return z;
    }

    private AlertRule starterRule(String orgId, String type, String name, String desc, String sev,
                                  boolean enabled, int threshold) {
        AlertRule r = new AlertRule();
        r.setOrgId(orgId);
        r.setRuleType(type);
        r.setName(name);
        r.setDescription(desc);
        r.setSeverity(sev);
        r.setEnabled(enabled);
        r.setThresholdSeconds(threshold);
        r.setNotifySecurityDesk(true);
        r.setNotifyCustodian(true);
        return r;
    }

    private void broadcastLiveEvent(String type, String summary, Object payload) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("type", type);
        msg.put("summary", summary);
        msg.put("timestamp", Instant.now().toString());
        msg.put("payload", payload);
        messagingTemplate.convertAndSend("/topic/live-events", msg);
    }
}
