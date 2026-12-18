package com.stanbic.botswana.assetmonitor.tenant.controller;

import com.stanbic.botswana.assetmonitor.tenant.model.InsurancePolicy;
import com.stanbic.botswana.assetmonitor.tenant.repository.InsurancePolicyRepository;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/insurance")
public class InsuranceController {

    private final InsurancePolicyRepository insurancePolicyRepository;

    public InsuranceController(InsurancePolicyRepository insurancePolicyRepository) {
        this.insurancePolicyRepository = insurancePolicyRepository;
    }

    @GetMapping
    public List<InsurancePolicy> listPolicies() {
        String orgId = TenantContext.getCurrentTenant();
        return insurancePolicyRepository.findByOrgIdOrderByCreatedAtDesc(orgId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','ASSET_MANAGER','OPERATIONS_OFFICER')")
    public ResponseEntity<?> createPolicy(@RequestBody InsurancePolicy policy) {
        if (policy == null || policy.getInsurerName() == null || policy.getInsurerName().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Insurer name is required"));
        }
        String orgId = TenantContext.getCurrentTenant();
        policy.setOrgId(orgId);
        policy.setInsurerName(policy.getInsurerName().trim());
        if (policy.getPolicyNumber() == null || policy.getPolicyNumber().isBlank()) {
            policy.setPolicyNumber("POL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        }
        if (policy.getStatus() == null || policy.getStatus().isBlank()) {
            policy.setStatus("ACTIVE");
        }
        return ResponseEntity.ok(insurancePolicyRepository.save(policy));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','ASSET_MANAGER','OPERATIONS_OFFICER')")
    public ResponseEntity<InsurancePolicy> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String orgId = TenantContext.getCurrentTenant();
        String status = body.get("status");
        if (status == null || status.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return insurancePolicyRepository.findByIdAndOrgId(id, orgId)
                .map(existing -> {
                    existing.setStatus(status.trim().toUpperCase());
                    return ResponseEntity.ok(insurancePolicyRepository.save(existing));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
