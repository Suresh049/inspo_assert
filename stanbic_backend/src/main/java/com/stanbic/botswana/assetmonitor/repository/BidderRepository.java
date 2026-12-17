package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.Bidder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BidderRepository extends JpaRepository<Bidder, Long> {
    List<Bidder> findByOrgIdOrderByCreatedAtDesc(String orgId);
    Optional<Bidder> findByIdAndOrgId(Long id, String orgId);
}
