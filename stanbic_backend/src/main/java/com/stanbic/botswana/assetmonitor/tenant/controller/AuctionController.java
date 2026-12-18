package com.stanbic.botswana.assetmonitor.tenant.controller;

import com.stanbic.botswana.assetmonitor.tenant.model.Auction;
import com.stanbic.botswana.assetmonitor.tenant.repository.AuctionRepository;
import com.stanbic.botswana.assetmonitor.platform.multitenancy.TenantContext;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auctions")
public class AuctionController {

    private final AuctionRepository auctionRepository;

    public AuctionController(AuctionRepository auctionRepository) {
        this.auctionRepository = auctionRepository;
    }

    @GetMapping
    public List<Auction> listAuctions() {
        String orgId = TenantContext.getCurrentTenant();
        return auctionRepository.findByOrgIdOrderByCreatedAtDesc(orgId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','ASSET_MANAGER','OPERATIONS_OFFICER')")
    public ResponseEntity<?> createAuction(@RequestBody Auction auction) {
        if (auction == null || auction.getTitle() == null || auction.getTitle().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Auction title is required"));
        }
        String orgId = TenantContext.getCurrentTenant();
        auction.setOrgId(orgId);
        auction.setTitle(auction.getTitle().trim());
        if (auction.getAuctionCode() == null || auction.getAuctionCode().isBlank()) {
            auction.setAuctionCode("AUC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        }
        if (auction.getStatus() == null || auction.getStatus().isBlank()) {
            auction.setStatus("SCHEDULED");
        }
        return ResponseEntity.ok(auctionRepository.save(auction));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','ASSET_MANAGER','OPERATIONS_OFFICER')")
    public ResponseEntity<Auction> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String orgId = TenantContext.getCurrentTenant();
        String status = body.get("status");
        if (status == null || status.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return auctionRepository.findByIdAndOrgId(id, orgId)
                .map(existing -> {
                    existing.setStatus(status.trim().toUpperCase());
                    return ResponseEntity.ok(auctionRepository.save(existing));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
