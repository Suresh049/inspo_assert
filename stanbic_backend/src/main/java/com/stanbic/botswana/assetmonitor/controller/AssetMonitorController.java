package com.stanbic.botswana.assetmonitor.controller;

import com.stanbic.botswana.assetmonitor.model.*;
import com.stanbic.botswana.assetmonitor.repository.*;
import com.stanbic.botswana.assetmonitor.service.LiveMonitoringService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
public class AssetMonitorController {

    private final FixedAssetRepository assetRepo;
    private final LocationZoneRepository zoneRepo;
    private final ReaderGatewayRepository readerRepo;
    private final AssetAlertRepository alertRepo;
    private final ReconciliationExceptionRepository reconRepo;
    private final LiveMonitoringService monitoringService;

    public AssetMonitorController(
            FixedAssetRepository assetRepo,
            LocationZoneRepository zoneRepo,
            ReaderGatewayRepository readerRepo,
            AssetAlertRepository alertRepo,
            ReconciliationExceptionRepository reconRepo,
            LiveMonitoringService monitoringService) {
        this.assetRepo = assetRepo;
        this.zoneRepo = zoneRepo;
        this.readerRepo = readerRepo;
        this.alertRepo = alertRepo;
        this.reconRepo = reconRepo;
        this.monitoringService = monitoringService;
    }

    @GetMapping("/dashboard/summary")
    public Map<String, Object> getDashboardSummary() {
        List<FixedAsset> assets = assetRepo.findAll();
        List<ReaderGateway> readers = readerRepo.findAll();
        List<AssetAlert> openAlerts = alertRepo.findByStatusOrderByTriggeredAtDesc("OPEN");
        long openExceptions = reconRepo.findAll().stream().filter(e -> !"RESOLVED".equals(e.getStatus())).count();
        long onlineAssets = assets.stream().filter(a -> "ONLINE".equals(a.getSignalStatus())).count();
        long inPlaceAssets = assets.stream().filter(a -> "IN_PLACE".equals(a.getTrackingStatus())).count();
        long onlineReaders = readers.stream().filter(r -> "ONLINE".equals(r.getStatus())).count();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalAssets", assets.size());
        summary.put("onlineAssets", onlineAssets);
        summary.put("inPlaceAssets", inPlaceAssets);
        summary.put("openAlerts", openAlerts.size());
        summary.put("openExceptions", openExceptions);
        summary.put("totalReaders", readers.size());
        summary.put("onlineReaders", onlineReaders);
        return summary;
    }

    @GetMapping("/assets")
    public List<FixedAsset> getAllAssets() {
        return assetRepo.findAll();
    }

    @PostMapping("/assets")
    public FixedAsset createAsset(@RequestBody FixedAsset asset) {
        if (asset.getSignalStatus() == null) asset.setSignalStatus("ONLINE");
        if (asset.getTrackingStatus() == null) asset.setTrackingStatus("IN_PLACE");
        FixedAsset saved = assetRepo.save(asset);
        monitoringService.recordAudit("TAG_LINKED", saved.getAssetTag(), saved.getAssetName(),
                null, saved.getRecordedZone() != null ? saved.getRecordedZone().getFullLocation() : null,
                "ADMIN", "INFO", "Registered fixed asset with " + saved.getTagType() + " tag.");
        return saved;
    }

    @PatchMapping("/assets/{id}/bind-tag")
    public FixedAsset bindTag(@PathVariable Long id, @RequestBody Map<String, String> body) {
        FixedAsset asset = assetRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Asset not found: " + id));
        if (body.containsKey("tagType")) asset.setTagType(body.get("tagType"));
        if (body.containsKey("rfidEpc")) asset.setRfidEpc(body.get("rfidEpc"));
        if (body.containsKey("bleBeaconMac")) asset.setBleBeaconMac(body.get("bleBeaconMac"));
        FixedAsset saved = assetRepo.save(asset);
        monitoringService.recordAudit("TAG_LINKED", saved.getAssetTag(), saved.getAssetName(),
                null, saved.getObservedZone() != null ? saved.getObservedZone().getFullLocation() : null,
                "ADMIN", "INFO", "Updated tag binding: " + saved.getTagType());
        return saved;
    }

    @GetMapping("/zones")
    public List<LocationZone> getAllZones() {
        return zoneRepo.findAll();
    }

    @GetMapping("/readers")
    public List<ReaderGateway> getAllReaders() {
        return readerRepo.findAll();
    }

    @PostMapping("/telemetry/ingest")
    public Map<String, Object> ingestTelemetry(@RequestBody Map<String, Object> payload) {
        String tag = Objects.toString(payload.get("tagIdentifier"), "");
        String readerCode = Objects.toString(payload.get("readerCode"), "");
        Integer rssi = payload.get("rssi") != null ? Integer.valueOf(payload.get("rssi").toString()) : -55;
        return monitoringService.ingestTagRead(tag, readerCode, rssi, "GATEWAY_API");
    }

    @PostMapping("/simulator/trigger")
    public Map<String, Object> triggerSimulation(@RequestBody Map<String, String> payload) {
        String scenario = payload.getOrDefault("scenario", "UNAUTHORISED_MOVE");
        String assetTag = payload.get("assetTag");
        monitoringService.simulateScenario(scenario, assetTag);
        return Map.of("status", "OK", "scenario", scenario);
    }

    @PostMapping("/readers/{id}/toggle-offline")
    public ReaderGateway toggleReaderOffline(@PathVariable Long id) {
        ReaderGateway reader = readerRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reader not found: " + id));
        if ("ONLINE".equals(reader.getStatus())) {
            reader.setStatus("OFFLINE");
            reader.setOfflineBufferedCount(3);
            monitoringService.recordAudit("GATEWAY_OFFLINE", reader.getReaderCode(), reader.getName(),
                    reader.getZone() != null ? reader.getZone().getFullLocation() : null, null,
                    "RESILIENCE_MONITOR", "WARNING", "Gateway offline; store-and-forward buffer activated.");
        } else {
            int replayed = reader.getOfflineBufferedCount() != null ? reader.getOfflineBufferedCount() : 0;
            reader.setStatus("ONLINE");
            reader.setOfflineBufferedCount(0);
            reader.setLastHeartbeatAt(java.time.Instant.now());
            monitoringService.recordAudit("GATEWAY_RECONNECTED", reader.getReaderCode(), reader.getName(),
                    null, reader.getZone() != null ? reader.getZone().getFullLocation() : null,
                    "RESILIENCE_MONITOR", "INFO", "Gateway reconnected; replayed " + replayed + " buffered events.");
        }
        return readerRepo.save(reader);
    }

    @PostMapping("/assets/{id}/lifecycle-action")
    public FixedAsset performLifecycleAction(@PathVariable Long id, @RequestBody Map<String, String> body) {
        FixedAsset asset = assetRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Asset not found: " + id));
        String action = body.getOrDefault("action", "REPAIR");
        String notes = body.getOrDefault("notes", "");
        switch (action) {
            case "MARK_LOST" -> {
                asset.setTrackingStatus("MISSING");
                asset.setSignalStatus("SIGNAL_LOST");
            }
            case "DISPOSE", "SELL", "DONATE" -> {
                asset.setTrackingStatus("DISPOSED");
                asset.setSignalStatus("SIGNAL_LOST");
            }
            case "REPAIR", "RESTORE" -> {
                asset.setTrackingStatus("IN_PLACE");
                asset.setSignalStatus("ONLINE");
                asset.setLastSeenAt(java.time.Instant.now());
            }
            case "CLONE" -> {
                FixedAsset clone = new FixedAsset();
                clone.setAssetTag(asset.getAssetTag() + "-CLN");
                clone.setAssetName(asset.getAssetName() + " (Copy)");
                clone.setCategory(asset.getCategory());
                clone.setSerialNumber(asset.getSerialNumber() + "-C");
                clone.setTagType("BARCODE_ONLY");
                clone.setCustodian(asset.getCustodian());
                clone.setDepartment(asset.getDepartment());
                clone.setBookValueBwp(asset.getBookValueBwp());
                clone.setRecordedZone(asset.getRecordedZone());
                clone.setObservedZone(asset.getObservedZone());
                clone.setSignalStatus("ONLINE");
                clone.setTrackingStatus("IN_PLACE");
                clone.setLastSeenAt(java.time.Instant.now());
                FixedAsset savedClone = assetRepo.save(clone);
                monitoringService.recordAudit("ASSET_CLONED", savedClone.getAssetTag(), savedClone.getAssetName(),
                        null, null, "ADMIN", "INFO", "Cloned from " + asset.getAssetTag());
                return savedClone;
            }
            default -> { }
        }
        FixedAsset saved = assetRepo.save(asset);
        monitoringService.recordAudit("LIFECYCLE_" + action, saved.getAssetTag(), saved.getAssetName(),
                null, saved.getObservedZone() != null ? saved.getObservedZone().getFullLocation() : null,
                "ADMIN", "INFO", "Lifecycle action " + action + (notes.isBlank() ? "" : ": " + notes));
        return saved;
    }
}
