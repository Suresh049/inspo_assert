package com.stanbic.botswana.assetmonitor.platform.config;

import com.stanbic.botswana.assetmonitor.tenant.model.AlertRule;
import com.stanbic.botswana.assetmonitor.tenant.repository.AlertRuleRepository;
import com.stanbic.botswana.assetmonitor.platform.model.AppUser;
import com.stanbic.botswana.assetmonitor.platform.repository.AppUserRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.AssetAlert;
import com.stanbic.botswana.assetmonitor.tenant.repository.AssetAlertRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.Auction;
import com.stanbic.botswana.assetmonitor.tenant.model.AuditTrailEvent;
import com.stanbic.botswana.assetmonitor.tenant.repository.AuditTrailEventRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.FixedAsset;
import com.stanbic.botswana.assetmonitor.tenant.repository.FixedAssetRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.LocationZone;
import com.stanbic.botswana.assetmonitor.tenant.repository.LocationZoneRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.MovementApproval;
import com.stanbic.botswana.assetmonitor.tenant.repository.MovementApprovalRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.OperationalRecord;
import com.stanbic.botswana.assetmonitor.tenant.repository.OperationalRecordRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.ReaderGateway;
import com.stanbic.botswana.assetmonitor.tenant.repository.ReaderGatewayRepository;
import com.stanbic.botswana.assetmonitor.tenant.model.ReconciliationException;
import com.stanbic.botswana.assetmonitor.tenant.repository.ReconciliationExceptionRepository;
import com.stanbic.botswana.assetmonitor.platform.model.RetentionPolicy;
import com.stanbic.botswana.assetmonitor.platform.repository.RetentionPolicyRepository;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import com.stanbic.botswana.assetmonitor.platform.model.TenantOrganization;
import com.stanbic.botswana.assetmonitor.platform.repository.TenantOrganizationRepository;
import com.stanbic.botswana.assetmonitor.platform.service.TenantProvisioningService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true", matchIfMissing = false)
public class DataSeeder implements CommandLineRunner {

    private static final String STANBIC_TENANT = TenantContext.DEFAULT_TENANT;
    private static final String FAIRGROUNDS_TENANT = "ORG-STANBIC-FG";

    private final LocationZoneRepository zoneRepo;
    private final ReaderGatewayRepository readerRepo;
    private final FixedAssetRepository assetRepo;
    private final AlertRuleRepository ruleRepo;
    private final MovementApprovalRepository approvalRepo;
    private final AssetAlertRepository alertRepo;
    private final ReconciliationExceptionRepository reconRepo;
    private final AuditTrailEventRepository auditRepo;
    private final OperationalRecordRepository opRepo;
    private final TenantOrganizationRepository tenantRepo;
    private final RetentionPolicyRepository retentionRepo;
    private final TenantProvisioningService provisioningService;
    private final AppUserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            LocationZoneRepository zoneRepo,
            ReaderGatewayRepository readerRepo,
            FixedAssetRepository assetRepo,
            AlertRuleRepository ruleRepo,
            MovementApprovalRepository approvalRepo,
            AssetAlertRepository alertRepo,
            ReconciliationExceptionRepository reconRepo,
            AuditTrailEventRepository auditRepo,
            OperationalRecordRepository opRepo,
            TenantOrganizationRepository tenantRepo,
            RetentionPolicyRepository retentionRepo,
            TenantProvisioningService provisioningService,
            AppUserRepository userRepo,
            PasswordEncoder passwordEncoder) {
        this.zoneRepo = zoneRepo;
        this.readerRepo = readerRepo;
        this.assetRepo = assetRepo;
        this.ruleRepo = ruleRepo;
        this.approvalRepo = approvalRepo;
        this.alertRepo = alertRepo;
        this.reconRepo = reconRepo;
        this.auditRepo = auditRepo;
        this.opRepo = opRepo;
        this.tenantRepo = tenantRepo;
        this.retentionRepo = retentionRepo;
        this.provisioningService = provisioningService;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        System.out.println("[DataSeeder] Starting run()...");
        seedTenantsSecurityAndRetention();
        System.out.println("[DataSeeder] Tenants, security, and retention seeded.");
        try {
            TenantContext.setCurrentTenant(STANBIC_TENANT);
            seedOperationalRecords();
            System.out.println("[DataSeeder] Operational records seeded.");
            seedCoreEoiData();
            System.out.println("[DataSeeder] Core EOI data seeded.");
        } finally {
            TenantContext.clear();
        }
    }

    private void seedTenantsSecurityAndRetention() {
        Instant now = Instant.now();

        if (!tenantRepo.existsById(STANBIC_TENANT)) {
            TenantOrganization bw = new TenantOrganization();
            bw.setOrgId(STANBIC_TENANT);
            bw.setOrgName("Stanbic Bank Botswana");
            bw.setDescription("Headquarters & National Branch Fixed Asset Monitoring");
            bw.setEmail("assetops@stanbic.co.bw");
            bw.setPhoneNo("+267 361 8000");
            bw.setWebsite("https://www.stanbicbank.co.bw");
            bw.setIndustry("Banking & Financial Services");
            bw.setEmployeeRange("500+");
            bw.setPlan("ENTERPRISE");
            bw.setCurrency("BWP");
            bw.setDateFormat("YYYY-MM-DD");
            bw.setTimezone("Africa/Gaborone");
            bw.setAddressLine("Plot 50672, Fairgrounds Office Park");
            bw.setCity("Gaborone");
            bw.setCountry("Botswana");
            bw.setActive(true);
            bw.setCreatedAt(now);
            tenantRepo.save(bw);
        }

        if (!retentionRepo.existsById(STANBIC_TENANT)) {
            RetentionPolicy bwRetention = new RetentionPolicy();
            bwRetention.setOrgId(STANBIC_TENANT);
            bwRetention.setTelemetryDays(90);
            bwRetention.setAuditDays(2555);
            bwRetention.setUpdatedBy("admin@stanbic.co.bw");
            bwRetention.setUpdatedAt(now);
            retentionRepo.save(bwRetention);
        }
        provisioningService.provisionDefaultsForOrganization(STANBIC_TENANT, "ENTERPRISE", "admin@stanbic.co.bw");

        if (!tenantRepo.existsById(FAIRGROUNDS_TENANT)) {
            TenantOrganization fg = new TenantOrganization();
            fg.setOrgId(FAIRGROUNDS_TENANT);
            fg.setOrgName("Fairgrounds Branch Pilot");
            fg.setDescription("Fairgrounds Branch RFID & BLE Gate Pilot");
            fg.setEmail("fairgrounds@stanbic.co.bw");
            fg.setPhoneNo("+267 361 8200");
            fg.setWebsite("https://www.stanbicbank.co.bw");
            fg.setIndustry("Banking & Financial Services");
            fg.setEmployeeRange("50-200");
            fg.setPlan("STANDARD");
            fg.setCurrency("BWP");
            fg.setDateFormat("YYYY-MM-DD");
            fg.setTimezone("Africa/Gaborone");
            fg.setAddressLine("Fairgrounds Financial Park");
            fg.setCity("Gaborone");
            fg.setCountry("Botswana");
            fg.setActive(true);
            fg.setCreatedAt(now);
            tenantRepo.save(fg);
        }
        provisioningService.provisionDefaultsForOrganization(FAIRGROUNDS_TENANT, "STANDARD", "admin@stanbic.co.bw");

        seedUserIfMissing("admin@stanbic.co.bw", "Stanbic Admin", "SYSTEM_ADMIN", "IT & Asset Governance", "+267 361 8001");
        seedUserIfMissing("secops@stanbic.co.bw", "Kagiso Molefe", "SECURITY_OPS", "Physical Security", "+267 361 8002");
        seedUserIfMissing("audit@stanbic.co.bw", "Lesego Phiri", "AUDIT_OFFICER", "Internal Audit", "+267 361 8003");
        seedUserIfMissing("facilities@stanbic.co.bw", "Thabo Modise", "FACILITIES_MANAGER", "Facilities & Branch Ops", "+267 361 8004");
    }

    private void seedUserIfMissing(String email, String fullName, String role, String department, String phoneNo) {
        if (userRepo.existsByEmailIgnoreCase(email)) {
            return;
        }
        AppUser user = new AppUser();
        user.setOrgId(STANBIC_TENANT);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("Stanbic@2026"));
        user.setFullName(fullName);
        user.setInitials(AppUser.computeInitials(fullName));
        user.setPhoneNo(phoneNo);
        user.setDepartment(department);
        user.setRole(role);
        user.setMfaEnabled(false);
        user.setActive(true);
        user.setLanguage("en");
        user.setDateFormat("YYYY-MM-DD");
        user.setTimezone("Africa/Gaborone");
        user.setPasswordUpdatedAt(Instant.now());
        userRepo.save(user);
    }

    private void seedOperationalRecords() {
        if (opRepo.count() == 0) {
            Instant t = Instant.now();
            opRepo.saveAll(List.of(
                    op("INCIDENT", "INC-2026-014", "SBB-FA-00104", "Diebold Nixdorf ATM Terminal", "ATM Card Reader Jam", "Scheduled technician visit at Fairgrounds Branch.", "Mphoentle Tau", "IN_PROGRESS", "3200.00", t.minus(2, ChronoUnit.DAYS), t.plus(1, ChronoUnit.DAYS)),
                    op("MAINTENANCE", "MNT-2026-089", "SBB-FA-00102", "Glory Cash Recycler CI-100", "Quarterly Preventive Calibration", "Sensor cleaning and firmware verification.", "Glory Botswana Support", "COMPLETED", "4500.00", t.minus(5, ChronoUnit.DAYS), t.plus(85, ChronoUnit.DAYS)),
                    op("CONTRACT", "CNT-2026-011", "SBB-FA-00101", "Cisco Core Switch Catalyst 9500", "Cisco SmartNet 24x7 Hardware SLA", "Annual core network support contract.", "Dimension Data Botswana", "ACTIVE", "42000.00", t.minus(60, ChronoUnit.DAYS), t.plus(305, ChronoUnit.DAYS)),
                    op("INSURANCE", "INS-2026-004", "SBB-FA-00106", "Biometric Vault Access Controller", "All-Risk Electronic & Security Cover", "Comprehensive premises hardware policy.", "Botswana Insurance Company", "ACTIVE", "18500.00", t.minus(90, ChronoUnit.DAYS), t.plus(275, ChronoUnit.DAYS)),
                    op("CUSTODY_TRANSFER", "CST-2026-032", "SBB-FA-00107", "ThinkPad X1 Carbon Executive", "Handover: IT Stores -> Corporate Banking", "Signed digital handover to Bontle Seretse.", "Bontle Seretse", "COMPLETED", "0.00", t.minus(14, ChronoUnit.DAYS), null),
                    op("AUDIT_INSPECTION", "AUD-2026-Q4", "SBB-FA-00103", "Dell PowerEdge R750 Server", "Q4 Physical & Tag Verification", "Verified in Core Data Centre L1 via Hybrid Reader.", "Internal Audit Team", "COMPLETED", "0.00", t.minus(1, ChronoUnit.DAYS), null),
                    op("DISPOSAL", "DSP-2026-007", "SBB-FA-00088", "Legacy Teller Dot-Matrix Printer", "End-of-Life Decommission & Auction", "Approved by Disposal Committee; wiped and tagged.", "Auctions Botswana", "DISPOSED", "1200.00", t.minus(20, ChronoUnit.DAYS), null)
            ));
        }
    }

    private void seedCoreEoiData() {
        if (zoneRepo.countForTenant(STANBIC_TENANT) > 0) return;

        // 1. Designated Zones across Stanbic Bank Botswana Buildings & Floors
        LocationZone hqGroundHall = zone("SBB-HQ-GF-BH", "Stanbic House HQ (Gaborone)", "Ground Floor", "Main Banking Hall", false, false, false);
        LocationZone hqGroundExit = zone("SBB-HQ-GF-EX", "Stanbic House HQ (Gaborone)", "Ground Floor", "Main Security Exit Gate", true, true, false);
        LocationZone hqL1Server = zone("SBB-HQ-L1-DC", "Stanbic House HQ (Gaborone)", "Level 1", "Core Data Centre", false, true, false);
        LocationZone hqL2Exec = zone("SBB-HQ-L2-EX", "Stanbic House HQ (Gaborone)", "Level 2", "Executive & Treasury Wing", false, true, false);
        LocationZone hqBasementVault = zone("SBB-HQ-B1-VL", "Stanbic House HQ (Gaborone)", "Basement B1", "Cash & Bullion Vault", false, true, false);
        LocationZone fairgroundsBranch = zone("SBB-FG-GF-OP", "Fairgrounds Branch", "Ground Floor", "Teller & Operations Zone", false, false, false);
        LocationZone francistownBranch = zone("SBB-FT-GF-OP", "Francistown Branch", "Ground Floor", "Customer Service & ATM Bay", false, false, false);
        LocationZone offPremises = zone("SBB-EXT-PERIM", "External / Off-Premises", "Perimeter", "Outside Bank Premises", false, true, true);
        zoneRepo.saveAll(List.of(hqGroundHall, hqGroundExit, hqL1Server, hqL2Exec, hqBasementVault, fairgroundsBranch, francistownBranch, offPremises));

        // 2. RFID / BLE Reader Gateways
        readerRepo.saveAll(List.of(
                reader("RDR-HQ-GF-01", "HQ Banking Hall BLE Gateway", "BLE_GATEWAY", hqGroundHall, "10.24.10.11", -75),
                reader("RDR-HQ-EXIT-01", "HQ Main Exit UHF Portal", "UHF_RFID", hqGroundExit, "10.24.10.12", -68),
                reader("RDR-HQ-DC-01", "HQ Data Centre Dual Reader", "HYBRID", hqL1Server, "10.24.11.20", -70),
                reader("RDR-HQ-EXEC-01", "HQ Level 2 Corridor Gateway", "BLE_GATEWAY", hqL2Exec, "10.24.12.15", -75),
                reader("RDR-HQ-VAULT-01", "HQ Vault Security Portal", "UHF_RFID", hqBasementVault, "10.24.13.05", -65),
                reader("RDR-FG-GF-01", "Fairgrounds Teller Gateway", "HYBRID", fairgroundsBranch, "10.24.20.10", -75),
                reader("RDR-FT-GF-01", "Francistown Branch Gateway", "BLE_GATEWAY", francistownBranch, "10.24.30.10", -75),
                reader("RDR-EXT-01", "Perimeter Gate Sensor", "UHF_RFID", offPremises, "10.24.99.01", -80)
        ));

        // 3. Configurable Alert Rules (EOI 2.3)
        ruleRepo.saveAll(List.of(
                rule("UNAUTHORISED_MOVEMENT", "Unauthorised Asset Movement", "Trigger when an asset moves between zones without an approved movement pass.", "CRITICAL", true, 0),
                rule("PREMISES_REMOVAL", "Removal from Designated Premises", "Trigger when an asset crosses an exit gate or external perimeter without clearance.", "CRITICAL", true, 0),
                rule("MISSING_ASSET", "Missing Asset Detection", "Trigger when an asset has not been seen for longer than the verification window.", "HIGH", true, 86400),
                rule("SIGNAL_LOSS", "Tracking Signal Loss", "Trigger when a BLE/RFID tag heartbeat times out.", "MEDIUM", true, 1800)
        ));

        // 4. Fixed Assets with Existing Bank Tags + Live RFID/BLE Tags
        Instant now = Instant.now();
        FixedAsset a1 = asset("SBB-FA-00101", "Cisco Core Switch Catalyst 9500", "IT Infrastructure", "CSW-9500-BW01", "HYBRID", "E280117000000201A101", "AA:BB:CC:11:22:01", "Kabo Modise", "IT Operations", "145000.00", hqL1Server, hqL1Server, "RDR-HQ-DC-01", -48, now, "ONLINE", "IN_PLACE");
        FixedAsset a2 = asset("SBB-FA-00102", "Glory Cash Recycler CI-100", "Cash Handling", "GLR-CI100-882", "UHF_RFID", "E280117000000201A102", null, "Thaboentle Kgosi", "Branch Operations", "210000.00", hqGroundHall, hqGroundHall, "RDR-HQ-GF-01", -52, now, "ONLINE", "IN_PLACE");
        FixedAsset a3 = asset("SBB-FA-00103", "Dell PowerEdge R750 Server", "IT Infrastructure", "DPE-R750-441", "HYBRID", "E280117000000201A103", "AA:BB:CC:11:22:03", "Kabo Modise", "IT Operations", "185000.00", hqL1Server, hqL1Server, "RDR-HQ-DC-01", -46, now, "ONLINE", "IN_PLACE");
        FixedAsset a4 = asset("SBB-FA-00104", "Diebold Nixdorf ATM Terminal", "Banking Terminal", "DN-ATM-209", "UHF_RFID", "E280117000000201A104", null, "Mphoentle Tau", "Retail Banking", "320000.00", fairgroundsBranch, fairgroundsBranch, "RDR-FG-GF-01", -54, now, "ONLINE", "IN_PLACE");
        FixedAsset a5 = asset("SBB-FA-00105", "Treasury Bloomberg Terminal", "IT Equipment", "BLM-TRM-019", "BLE_BEACON", null, "AA:BB:CC:11:22:05", "Lesego Molefe", "Global Markets", "68000.00", hqL2Exec, hqGroundHall, "RDR-HQ-GF-01", -61, now.minus(4, ChronoUnit.MINUTES), "ONLINE", "UNAUTHORISED_MOVE");
        FixedAsset a6 = asset("SBB-FA-00106", "Biometric Vault Access Controller", "Security", "BIO-VLT-771", "UHF_RFID", "E280117000000201A106", null, "Neo Sebego", "Physical Security", "95000.00", hqBasementVault, hqBasementVault, "RDR-HQ-VAULT-01", -50, now, "ONLINE", "IN_PLACE");
        FixedAsset a7 = asset("SBB-FA-00107", "ThinkPad X1 Carbon Executive", "IT Equipment", "LNV-X1C-330", "BLE_BEACON", null, "AA:BB:CC:11:22:07", "Bontle Seretse", "Corporate Banking", "34500.00", hqL2Exec, hqL2Exec, "RDR-HQ-EXEC-01", -57, now.minus(45, ChronoUnit.MINUTES), "SIGNAL_LOST", "IN_PLACE");
        FixedAsset a8 = asset("SBB-FA-00108", "HP LaserJet Enterprise M612", "Office Equipment", "HPL-M612-512", "BLE_BEACON", null, "AA:BB:CC:11:22:08", "Goitseone Ndlovu", "Francistown Branch", "28000.00", francistownBranch, francistownBranch, "RDR-FT-GF-01", -59, now, "ONLINE", "IN_PLACE");
        assetRepo.saveAll(List.of(a1, a2, a3, a4, a5, a6, a7, a8));

        // 5. Approved Movement Pass (for a4)
        MovementApproval pass = new MovementApproval();
        pass.setOrgId(STANBIC_TENANT);
        pass.setPassNumber("GP-SBB-2026-041");
        pass.setAsset(a4);
        pass.setFromZone(fairgroundsBranch);
        pass.setToZone(hqGroundHall);
        pass.setApprovedBy("Head of Facilities (Gaborone)");
        pass.setReason("Scheduled firmware & hardware servicing at HQ");
        pass.setValidFrom(now.minus(1, ChronoUnit.HOURS));
        pass.setValidUntil(now.plus(48, ChronoUnit.HOURS));
        pass.setActive(true);
        approvalRepo.save(pass);

        // 6. Initial Alert & Reconciliation Exception (for a5 and a7)
        AssetAlert alert1 = new AssetAlert();
        alert1.setOrgId(STANBIC_TENANT);
        alert1.setAlertType("UNAUTHORISED_MOVEMENT");
        alert1.setSeverity("CRITICAL");
        alert1.setAsset(a5);
        alert1.setFromLocation(hqL2Exec.getFullLocation());
        alert1.setToLocation(hqGroundHall.getFullLocation());
        alert1.setMessage("Unauthorised movement of SBB-FA-00105 from Executive & Treasury Wing to Main Banking Hall.");
        alert1.setStatus("OPEN");
        alert1.setTriggeredAt(now.minus(4, ChronoUnit.MINUTES));
        alertRepo.save(alert1);

        AssetAlert alert2 = new AssetAlert();
        alert2.setOrgId(STANBIC_TENANT);
        alert2.setAlertType("SIGNAL_LOSS");
        alert2.setSeverity("MEDIUM");
        alert2.setAsset(a7);
        alert2.setFromLocation(hqL2Exec.getFullLocation());
        alert2.setToLocation(hqL2Exec.getFullLocation());
        alert2.setMessage("Tracking signal lost for SBB-FA-00107 (ThinkPad X1 Carbon Executive) > 30 mins.");
        alert2.setStatus("OPEN");
        alert2.setTriggeredAt(now.minus(15, ChronoUnit.MINUTES));
        alertRepo.save(alert2);

        ReconciliationException ex1 = new ReconciliationException();
        ex1.setOrgId(STANBIC_TENANT);
        ex1.setAsset(a5);
        ex1.setExceptionType("LOCATION_MISMATCH");
        ex1.setRecordedLocation(hqL2Exec.getFullLocation());
        ex1.setObservedLocation(hqGroundHall.getFullLocation());
        ex1.setRecordedCustodian(a5.getCustodian());
        ex1.setRecordedDepartment(a5.getDepartment());
        ex1.setStatus("OPEN");
        ex1.setDetectedAt(now.minus(4, ChronoUnit.MINUTES));
        reconRepo.save(ex1);

        // 7. Initial Audit Trail
        auditRepo.saveAll(List.of(
                audit(now.minus(10, ChronoUnit.MINUTES), "TAG_LINKED", "SBB-FA-00101", "Cisco Core Switch Catalyst 9500", hqL1Server.getFullLocation(), hqL1Server.getFullLocation(), "SYSTEM_INIT", "INFO", "Linked existing bank tag SBB-FA-00101 to RFID EPC E280117000000201A101 & BLE AA:BB:CC:11:22:01"),
                audit(now.minus(4, ChronoUnit.MINUTES), "LOCATION_CHANGE", "SBB-FA-00105", "Treasury Bloomberg Terminal", hqL2Exec.getFullLocation(), hqGroundHall.getFullLocation(), "RDR-HQ-GF-01", "WARNING", "Detected in Main Banking Hall without an active movement pass."),
                audit(now.minus(4, ChronoUnit.MINUTES), "ALERT_TRIGGERED", "SBB-FA-00105", "Treasury Bloomberg Terminal", hqL2Exec.getFullLocation(), hqGroundHall.getFullLocation(), "ALERT_ENGINE", "CRITICAL", "Unauthorised movement alert raised.")
        ));
    }

    private LocationZone zone(String code, String building, String floor, String area, boolean exitGate, boolean restricted, boolean external) {
        LocationZone z = new LocationZone();
        z.setOrgId(STANBIC_TENANT);
        z.setZoneCode(code);
        z.setBuildingName(building);
        z.setFloorName(floor);
        z.setAreaName(area);
        z.setExitGate(exitGate);
        z.setRestricted(restricted);
        z.setExternalPremises(external);
        return z;
    }

    private ReaderGateway reader(String code, String name, String tech, LocationZone zone, String ip, int rssi) {
        ReaderGateway r = new ReaderGateway();
        r.setOrgId(STANBIC_TENANT);
        r.setReaderCode(code);
        r.setName(name);
        r.setTechnology(tech);
        r.setZone(zone);
        r.setIpAddress(ip);
        r.setStatus("ONLINE");
        r.setRssiThreshold(rssi);
        r.setLastHeartbeatAt(Instant.now());
        return r;
    }

    private AlertRule rule(String type, String name, String desc, String sev, boolean enabled, int threshold) {
        AlertRule r = new AlertRule();
        r.setOrgId(STANBIC_TENANT);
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

    private FixedAsset asset(String tag, String name, String cat, String serial, String tagType, String epc, String mac,
                             String custodian, String dept, String val, LocationZone rec, LocationZone obs,
                             String readerCode, int rssi, Instant seen, String sig, String track) {
        FixedAsset a = new FixedAsset();
        a.setOrgId(STANBIC_TENANT);
        a.setAssetTag(tag);
        a.setAssetName(name);
        a.setCategory(cat);
        a.setSerialNumber(serial);
        a.setTagType(tagType);
        a.setRfidEpc(epc);
        a.setBleBeaconMac(mac);
        a.setCustodian(custodian);
        a.setDepartment(dept);
        a.setBookValueBwp(new BigDecimal(val));
        a.setRecordedZone(rec);
        a.setObservedZone(obs);
        a.setLastReaderCode(readerCode);
        a.setLastRssi(rssi);
        a.setLastSeenAt(seen);
        a.setSignalStatus(sig);
        a.setTrackingStatus(track);
        return a;
    }

    private AuditTrailEvent audit(Instant at, String type, String tag, String name, String from, String to, String actor, String sev, String details) {
        AuditTrailEvent e = new AuditTrailEvent();
        e.setOrgId(STANBIC_TENANT);
        e.setOccurredAt(at);
        e.setEventType(type);
        e.setAssetTag(tag);
        e.setAssetName(name);
        e.setFromLocation(from);
        e.setToLocation(to);
        e.setActor(actor);
        e.setSeverity(sev);
        e.setDetails(details);
        return e;
    }

    private OperationalRecord op(String type, String ref, String tag, String assetName, String title, String desc,
                                 String party, String status, String amt, Instant recDate, Instant dueDate) {
        OperationalRecord o = new OperationalRecord();
        o.setOrgId(STANBIC_TENANT);
        o.setRecordType(type);
        o.setReferenceNo(ref);
        o.setAssetTag(tag);
        o.setAssetName(assetName);
        o.setTitle(title);
        o.setDescription(desc);
        o.setPartyOrVendor(party);
        o.setStatus(status);
        o.setAmountBwp(new BigDecimal(amt));
        o.setRecordDate(recDate);
        o.setDueDate(dueDate);
        return o;
    }
}
