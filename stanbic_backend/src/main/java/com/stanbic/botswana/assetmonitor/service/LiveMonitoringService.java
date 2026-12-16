package com.stanbic.botswana.assetmonitor.service;

import com.stanbic.botswana.assetmonitor.model.*;
import com.stanbic.botswana.assetmonitor.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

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
    private final SimpMessagingTemplate messagingTemplate;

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
            SimpMessagingTemplate messagingTemplate) {
        this.assetRepo = assetRepo;
        this.zoneRepo = zoneRepo;
        this.readerRepo = readerRepo;
        this.ruleRepo = ruleRepo;
        this.alertRepo = alertRepo;
        this.approvalRepo = approvalRepo;
        this.reconRepo = reconRepo;
        this.auditRepo = auditRepo;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public Map<String, Object> ingestTagRead(String tagIdentifier, String readerCode, Integer rssi, String actor) {
        FixedAsset asset = findAssetByAnyTag(tagIdentifier)
                .orElseThrow(() -> new IllegalArgumentException("Unknown tag identifier: " + tagIdentifier));
        ReaderGateway reader = readerRepo.findByReaderCode(readerCode)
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

            recordAudit("LOCATION_CHANGE", asset.getAssetTag(), asset.getAssetName(),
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
        List<FixedAsset> assets = assetRepo.findAll();
        if (assets.isEmpty()) return;

        FixedAsset target = (assetTag != null && !assetTag.isBlank())
                ? assetRepo.findByAssetTag(assetTag).orElse(assets.get(0))
                : assets.get(random.nextInt(assets.size()));

        List<ReaderGateway> readers = readerRepo.findAll();

        switch (scenario) {
            case "UNAUTHORISED_MOVE" -> {
                ReaderGateway alt = readers.stream()
                        .filter(r -> !r.getZone().isExternalPremises() && !r.getZone().isExitGate())
                        .filter(r -> target.getObservedZone() == null || !Objects.equals(r.getZone().getId(), target.getObservedZone().getId()))
                        .findFirst().orElse(readers.get(0));
                ingestTagRead(target.getAssetTag(), alt.getReaderCode(), -58, "SIMULATOR");
            }
            case "PREMISES_REMOVAL" -> {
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
        List<FixedAsset> assets = assetRepo.findAll();
        List<ReaderGateway> readers = readerRepo.findAll();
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
        ruleRepo.findByRuleType("SIGNAL_LOSS").ifPresent(rule -> {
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
        List<FixedAsset> assets = assetRepo.findAll();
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

        recordAudit("RECONCILIATION_RESOLVED", asset.getAssetTag(), asset.getAssetName(),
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
        alert.setStatus(status);
        if ("RESOLVED".equals(status)) {
            alert.setResolvedAt(Instant.now());
            alert.setResolvedBy(resolvedBy);
            alert.setResolutionNotes(notes);
            recordAudit("ALERT_RESOLVED", alert.getAsset().getAssetTag(), alert.getAsset().getAssetName(),
                    alert.getFromLocation(), alert.getToLocation(), resolvedBy, "INFO",
                    "Alert " + alert.getAlertType() + " resolved: " + notes);
        }
        AssetAlert saved = alertRepo.save(alert);
        broadcastLiveEvent("ALERT_UPDATED", alert.getAlertType() + " -> " + status, alert);
        return saved;
    }

    private Optional<FixedAsset> findAssetByAnyTag(String tag) {
        return assetRepo.findByAssetTag(tag)
                .or(() -> assetRepo.findByRfidEpc(tag))
                .or(() -> assetRepo.findByBleBeaconMac(tag));
    }

    private boolean isMovementApproved(FixedAsset asset, LocationZone destination) {
        Instant now = Instant.now();
        return approvalRepo.findByAssetIdAndActiveTrue(asset.getId()).stream()
                .anyMatch(p -> Objects.equals(p.getToZone().getId(), destination.getId())
                        && (p.getValidFrom() == null || !now.isBefore(p.getValidFrom()))
                        && (p.getValidUntil() == null || !now.isAfter(p.getValidUntil())));
    }

    private void triggerAlert(FixedAsset asset, String alertType, String fromLoc, String toLoc, String message) {
        AlertRule rule = ruleRepo.findByRuleType(alertType).orElse(null);
        if (rule != null && !rule.isEnabled()) return;
        if (alertRepo.existsByAssetIdAndAlertTypeAndStatusNot(asset.getId(), alertType, "RESOLVED")) {
            return;
        }
        AssetAlert alert = new AssetAlert();
        alert.setAlertType(alertType);
        alert.setSeverity(rule != null ? rule.getSeverity() : "HIGH");
        alert.setAsset(asset);
        alert.setFromLocation(fromLoc);
        alert.setToLocation(toLoc);
        alert.setMessage(message);
        alert.setStatus("OPEN");
        alert.setTriggeredAt(Instant.now());
        alertRepo.save(alert);

        recordAudit("ALERT_TRIGGERED", asset.getAssetTag(), asset.getAssetName(),
                fromLoc, toLoc, "ALERT_ENGINE", alert.getSeverity(), message);
        broadcastLiveEvent("ALERT_TRIGGERED", message, alert);
    }

    private ReconciliationException flagReconciliationIfNeeded(FixedAsset asset, String exceptionType) {
        if (reconRepo.existsByAssetIdAndStatusNot(asset.getId(), "RESOLVED")) {
            return null;
        }
        ReconciliationException ex = new ReconciliationException();
        ex.setAsset(asset);
        ex.setExceptionType(exceptionType);
        ex.setRecordedLocation(asset.getRecordedZone() != null ? asset.getRecordedZone().getFullLocation() : "Unassigned");
        ex.setObservedLocation(asset.getObservedZone() != null ? asset.getObservedZone().getFullLocation() : "Unknown");
        ex.setRecordedCustodian(asset.getCustodian());
        ex.setRecordedDepartment(asset.getDepartment());
        ex.setStatus("OPEN");
        ex.setDetectedAt(Instant.now());
        ReconciliationException saved = reconRepo.save(ex);

        recordAudit("RECONCILIATION_FLAGGED", asset.getAssetTag(), asset.getAssetName(),
                ex.getRecordedLocation(), ex.getObservedLocation(), "RECONCILIATION_ENGINE", "WARNING",
                "Flagged " + exceptionType + " for custodian " + asset.getCustodian());
        return saved;
    }

    public void recordAudit(String eventType, String assetTag, String assetName,
                            String fromLoc, String toLoc, String actor, String severity, String details) {
        AuditTrailEvent ev = new AuditTrailEvent();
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

    private void broadcastLiveEvent(String type, String summary, Object payload) {
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("type", type);
        msg.put("summary", summary);
        msg.put("timestamp", Instant.now().toString());
        msg.put("payload", payload);
        messagingTemplate.convertAndSend("/topic/live-events", msg);
    }
}
