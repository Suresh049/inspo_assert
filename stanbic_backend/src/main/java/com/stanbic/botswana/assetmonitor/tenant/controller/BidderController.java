package com.stanbic.botswana.assetmonitor.tenant.controller;

import com.stanbic.botswana.assetmonitor.tenant.model.Bidder;
import com.stanbic.botswana.assetmonitor.tenant.repository.BidderRepository;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/bidders")
public class BidderController {

    private final BidderRepository bidderRepository;

    public BidderController(BidderRepository bidderRepository) {
        this.bidderRepository = bidderRepository;
    }

    @GetMapping
    public List<Bidder> listBidders() {
        String orgId = TenantContext.getCurrentTenant();
        return bidderRepository.findByOrgIdOrderByCreatedAtDesc(orgId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','ASSET_MANAGER','OPERATIONS_OFFICER')")
    public ResponseEntity<?> createBidder(@RequestBody Bidder bidder) {
        if (bidder == null || bidder.getFullName() == null || bidder.getFullName().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Bidder fullName is required"));
        }
        String orgId = TenantContext.getCurrentTenant();
        bidder.setOrgId(orgId);
        bidder.setFullName(bidder.getFullName().trim());
        if (bidder.getBidderCode() == null || bidder.getBidderCode().isBlank()) {
            bidder.setBidderCode("BID-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        }
        if (bidder.getStatus() == null || bidder.getStatus().isBlank()) {
            bidder.setStatus("REGISTERED");
        }
        return ResponseEntity.ok(bidderRepository.save(bidder));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','ASSET_MANAGER','OPERATIONS_OFFICER')")
    public ResponseEntity<Bidder> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String orgId = TenantContext.getCurrentTenant();
        String status = body.get("status");
        if (status == null || status.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return bidderRepository.findByIdAndOrgId(id, orgId)
                .map(existing -> {
                    existing.setStatus(status.trim().toUpperCase());
                    return ResponseEntity.ok(bidderRepository.save(existing));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
