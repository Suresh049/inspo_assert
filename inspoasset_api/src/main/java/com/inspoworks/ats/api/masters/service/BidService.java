package com.inspoworks.ats.api.masters.service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.AuctionLot;
import com.inspoworks.ats.api.masters.model.Bid;
import com.inspoworks.ats.api.masters.model.Bidder;
import com.inspoworks.ats.api.masters.repository.AuctionLotRepository;
import com.inspoworks.ats.api.masters.repository.BidRepository;
import com.inspoworks.ats.api.masters.repository.BidderRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Service
public class BidService {

	private Logger logger = LogManager.getLogger(BidService.class);

	@Autowired
	private BidRepository bidRepository;

	@Autowired
	private AuctionLotRepository auctionLotRepository;

	@Autowired
	private BidderRepository bidderRepository;

	@Autowired
	private UserRepository userRepository;

	/**
	 * Place a bid on a lot
	 */
	public Bid placeBid(String lotId, Bid bid) {
		try {
			// Validate lot exists
			Optional<AuctionLot> lotOptional = auctionLotRepository.findById(lotId);
			if (!lotOptional.isPresent()) {
				throw new RuntimeException("Lot not found");
			}
			AuctionLot lot = lotOptional.get();

			// Validate lot is active
			if (!"ACTIVE".equals(lot.getStatus())) {
				throw new RuntimeException("Lot is not active for bidding");
			}

			// Validate bidder exists and is eligible
			Optional<Bidder> bidderOptional = bidderRepository.findById(bid.getBidderId());
			if (!bidderOptional.isPresent()) {
				throw new RuntimeException("Bidder not found");
			}
			Bidder bidder = bidderOptional.get();

			// Check bidder eligibility
			if (!"ACTIVE".equals(bidder.getStatus())) {
				throw new RuntimeException("Bidder is not active");
			}
			if (!"COMPLIANT".equals(bidder.getComplianceStatus())) {
				throw new RuntimeException("Bidder is not compliant");
			}

			// Validate bid amount
			if (bid.getBidAmount() == null || bid.getBidAmount().compareTo(BigDecimal.ZERO) <= 0) {
				throw new RuntimeException("Bid amount must be greater than zero");
			}

			// Check if bid amount is at least starting bid
			if (lot.getStartingBid() != null && bid.getBidAmount().compareTo(lot.getStartingBid()) < 0) {
				throw new RuntimeException("Bid amount must be at least equal to starting bid: " + lot.getStartingBid());
			}

			// Check if bid amount is higher than current bid
			if (lot.getCurrentBid() != null && bid.getBidAmount().compareTo(lot.getCurrentBid()) <= 0) {
				throw new RuntimeException("Bid amount must be higher than current bid: " + lot.getCurrentBid());
			}

			// Set bid details
			bid.setLotId(lotId);
			bid.setBidId(CommonUtil.getID("BID", bidRepository.count()));
			bid.setBidTime(new Date());
			if (bid.getStatus() == null || bid.getStatus().isEmpty()) {
				bid.setStatus("ACTIVE");
			}

			

			CommonUtil.setCreatedOn(bid);

			// Save bid
			Bid savedBid = bidRepository.save(bid);

			// Update previous bids to OUTBID status
			List<Bid> previousBids = bidRepository.findByLotIdAndStatus(lotId, "ACTIVE");
			for (Bid prevBid : previousBids) {
				if (!prevBid.getBidId().equals(savedBid.getBidId())) {
					prevBid.setStatus("OUTBID");
					bidRepository.save(prevBid);
				}
			}

			// Update lot current bid
			lot.setCurrentBid(bid.getBidAmount());
			auctionLotRepository.save(lot);

			return savedBid;
		} catch (Exception e) {
			logger.error("Error placing bid", e);
			throw new RuntimeException("Error placing bid: " + e.getMessage());
		}
	}

	/**
	 * Get all bids for a lot
	 */
	public List<Bid> getBidsForLot(String lotId) {
		try {
			return bidRepository.findByLotIdOrderByBidAmountDesc(lotId);
		} catch (Exception e) {
			logger.error("Error getting bids for lot: " + lotId, e);
			return List.of();
		}
	}

	/**
	 * Get all bids for a bidder
	 */
	public List<Bid> getBidsForBidder(String bidderId) {
		try {
			return bidRepository.findByBidderId(bidderId);
		} catch (Exception e) {
			logger.error("Error getting bids for bidder: " + bidderId, e);
			return List.of();
		}
	}

	/**
	 * Get winning bid for a lot
	 */
	public Bid getWinningBid(String lotId) {
		try {
			return bidRepository.findTopByLotIdOrderByBidAmountDesc(lotId);
		} catch (Exception e) {
			logger.error("Error getting winning bid for lot: " + lotId, e);
			return null;
		}
	}

	/**
	 * Withdraw a bid
	 */
	public Bid withdrawBid(String bidId) {
		try {
			Optional<Bid> optional = bidRepository.findById(bidId);
			if (optional.isPresent()) {
				Bid bid = optional.get();
				if ("ACTIVE".equals(bid.getStatus())) {
					bid.setStatus("WITHDRAWN");
					CommonUtil.setModifiedOn(bid);
					return bidRepository.save(bid);
				} else {
					throw new RuntimeException("Bid cannot be withdrawn. Current status: " + bid.getStatus());
				}
			}
			throw new RuntimeException("Bid not found");
		} catch (Exception e) {
			logger.error("Error withdrawing bid: " + bidId, e);
			throw new RuntimeException("Error withdrawing bid: " + e.getMessage());
		}
	}

	public Page<Bidder> bidderPagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return bidRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return bidRepository.findAllPages(pageable);
	    }
	}

}
