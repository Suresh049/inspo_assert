package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.Auction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AuctionRepository extends JpaRepository<Auction, Long> {
    List<Auction> findByOrgIdOrderByCreatedAtDesc(String orgId);
    Optional<Auction> findByIdAndOrgId(Long id, String orgId);
}
