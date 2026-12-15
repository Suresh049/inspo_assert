package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.BidderCompliance;

@Repository
public interface BidderComplianceRepository extends BaseRepository<BidderCompliance, String> {

	List<BidderCompliance> findByBidderId(String bidderId);

	List<BidderCompliance> findByBidderIdAndStatus(String bidderId, String status);

	List<BidderCompliance> findByBidderIdOrderByCheckDateDesc(String bidderId);

	List<BidderCompliance> findByBidderIdAndCheckType(String bidderId, String checkType);

	List<BidderCompliance> findByBidderIdAndCheckTypeAndComplianceIdNot(
        String bidderId, String checkType, String complianceId);
}
