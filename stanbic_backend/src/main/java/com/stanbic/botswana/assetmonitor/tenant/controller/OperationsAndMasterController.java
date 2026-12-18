package com.stanbic.botswana.assetmonitor.tenant.controller;

import com.stanbic.botswana.assetmonitor.tenant.service.LiveMonitoringService;
import com.stanbic.botswana.assetmonitor.tenant.model.LocationZone;
import com.stanbic.botswana.assetmonitor.tenant.repository.LocationZoneRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.OperationalRecord;
import com.stanbic.botswana.assetmonitor.tenant.repository.OperationalRecordRepository;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
import java.util.Random;

@RestController
@RequestMapping("/api")
public class OperationsAndMasterController {

    private final OperationalRecordRepository opRepo;
    private final LocationZoneRepository zoneRepo;
    private final LiveMonitoringService monitoringService;

    public OperationsAndMasterController(
            OperationalRecordRepository opRepo,
            LocationZoneRepository zoneRepo,
            LiveMonitoringService monitoringService) {
        this.opRepo = opRepo;
        this.zoneRepo = zoneRepo;
        this.monitoringService = monitoringService;
    }

    @GetMapping("/operations")
    public List<OperationalRecord> getOperations(@RequestParam(required = false) String type) {
        String orgId = TenantContext.getCurrentTenant();
        if (type != null && !type.isBlank()) {
            return opRepo.findByRecordTypeForTenantOrderByRecordDateDesc(type, orgId);
        }
        return opRepo.findAllForTenantOrderByRecordDateDesc(orgId);
    }

    @PostMapping("/operations")
    public OperationalRecord createOperation(@RequestBody OperationalRecord record) {
        record.setOrgId(TenantContext.getCurrentTenant());
        if (record.getReferenceNo() == null || record.getReferenceNo().isBlank()) {
            record.setReferenceNo(record.getRecordType().substring(0, Math.min(3, record.getRecordType().length()))
                    + "-" + (1000 + new Random().nextInt(9000)));
        }
        if (record.getRecordDate() == null) {
            record.setRecordDate(Instant.now());
        }
        OperationalRecord saved = opRepo.save(record);
        monitoringService.recordAudit(
                saved.getRecordType(),
                saved.getAssetTag() != null ? saved.getAssetTag() : "SYSTEM",
                saved.getAssetName() != null ? saved.getAssetName() : saved.getTitle(),
                null, null,
                saved.getPartyOrVendor() != null ? saved.getPartyOrVendor() : "ADMIN",
                "INFO",
                saved.getTitle() + " (" + saved.getReferenceNo() + ")"
        );
        return saved;
    }

    @PatchMapping("/operations/{id}/status")
    public OperationalRecord updateOperationStatus(@PathVariable Long id, @RequestBody java.util.Map<String, String> body) {
        OperationalRecord rec = opRepo.findById(id).orElseThrow();
        monitoringService.verifyTenantAccess(rec.getOrgId());
        rec.setStatus(body.getOrDefault("status", "COMPLETED"));
        return opRepo.save(rec);
    }

    @PostMapping("/zones")
    public LocationZone createZone(@RequestBody LocationZone zone) {
        zone.setOrgId(TenantContext.getCurrentTenant());
        return zoneRepo.save(zone);
    }
}
