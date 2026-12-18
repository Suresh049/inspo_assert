package com.stanbic.botswana.assetmonitor.tenant.controller;

import com.stanbic.botswana.assetmonitor.tenant.model.AssetAlert;
import com.stanbic.botswana.assetmonitor.tenant.repository.AssetAlertRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.FixedAsset;
import com.stanbic.botswana.assetmonitor.tenant.repository.FixedAssetRepository;
import com.stanbic.botswana.assetmonitor.tenant.service.LiveMonitoringService;
import com.stanbic.botswana.assetmonitor.tenant.model.LocationZone;
import com.stanbic.botswana.assetmonitor.tenant.repository.LocationZoneRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.ReaderGateway;
import com.stanbic.botswana.assetmonitor.tenant.repository.ReaderGatewayRepository;
import com.stanbic.botswana.assetmonitor.tenant.repository.ReconciliationExceptionRepository;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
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
        String orgId = TenantContext.getCurrentTenant();
        List<FixedAsset> assets = assetRepo.findAllForTenant(orgId);
        List<ReaderGateway> readers = readerRepo.findAllForTenant(orgId);
        List<AssetAlert> openAlerts = alertRepo.findByStatusForTenantOrderByTriggeredAtDesc("OPEN", orgId);
        long openExceptions = reconRepo.findAllForTenantOrderByDetectedAtDesc(orgId).stream()
                .filter(e -> !"RESOLVED".equals(e.getStatus()))
                .count();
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
        return assetRepo.findAllForTenant(TenantContext.getCurrentTenant());
    }

    @PostMapping("/assets")
    public FixedAsset createAsset(@RequestBody FixedAsset asset) {
        asset.setOrgId(TenantContext.getCurrentTenant());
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
        monitoringService.verifyTenantAccess(asset.getOrgId());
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
        String orgId = TenantContext.getCurrentTenant();
        monitoringService.ensureStarterZonesAndRules(orgId);
        return zoneRepo.findAllForTenant(orgId);
    }

    @GetMapping("/readers")
    public List<ReaderGateway> getAllReaders() {
        return readerRepo.findAllForTenant(TenantContext.getCurrentTenant());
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
}
