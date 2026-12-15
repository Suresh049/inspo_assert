package com.inspoworks.ats.api.masters.service;

import java.time.ZoneId;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;


import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Auction;
import com.inspoworks.ats.api.masters.model.AuctionLot;
import com.inspoworks.ats.api.masters.repository.AuctionLotRepository;
import com.inspoworks.ats.api.masters.repository.AuctionRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import org.springframework.scheduling.annotation.Scheduled;

@Service
public class AuctionService {

	private Logger logger = LogManager.getLogger(AuctionService.class);

	@Autowired
	private AuctionRepository auctionRepository;

	@Autowired
	private AuctionLotRepository auctionLotRepository;

	@Autowired
	private UserRepository userRepository;

	/**
	 * Create a new auction
	 */
	public Auction createAuction(Auction auction) {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				auction.setAuctionId(CommonUtil.getID("AUC", auctionRepository.count()));
				if (auction.getAuctionNumber() == null || auction.getAuctionNumber().isEmpty()) {
					auction.setAuctionNumber("AUC-" + new Date().getTime());
				}
				if (auction.getStatus() == null || auction.getStatus().isEmpty()) {
					auction.setStatus("SCHEDULED");
				}
				CommonUtil.setCreatedOn(auction);
				return auctionRepository.save(auction);
			}
		} catch (Exception e) {
			logger.error("Error creating auction", e);
		}
		return null;
	}

// public Auction updateAuction(Auction auction) {
//     try {
//         Optional<Auction> optional = auctionRepository.findById(auction.getAuctionId());
//         if (optional.isPresent()) {
//             Auction existing = optional.get();
//             existing.setAuctionNumber(auction.getAuctionNumber());
//             existing.setAuctionName(auction.getAuctionName());
//             existing.setScheduledDate(auction.getScheduledDate());
//             existing.setStartTime(auction.getStartTime());
//             existing.setEndTime(auction.getEndTime());
//             existing.setLocation(auction.getLocation());
//             existing.setStatus(auction.getStatus());
//             existing.setNotes(auction.getNotes());
//             CommonUtil.setModifiedOn(existing);
//             return auctionRepository.save(existing);  // uses built-in save()
//         }
//     } catch (Exception e) {
//         logger.error("Error updating auction", e);
//         throw e;
//     }
//     return null;
// }
	public Auction updateAuction(Auction auction) {
    try {
        Optional<Auction> optional = auctionRepository.findById(auction.getAuctionId());
        if (optional.isPresent()) {
            Auction existing = optional.get();
            existing.setAuctionNumber(auction.getAuctionNumber());
            existing.setAuctionName(auction.getAuctionName());
            existing.setScheduledDate(auction.getScheduledDate());
            existing.setStartTime(auction.getStartTime());
            existing.setEndTime(auction.getEndTime());
            existing.setLocation(auction.getLocation());
            existing.setStatus(auction.getStatus());
            existing.setNotes(auction.getNotes());
            CommonUtil.setModifiedOn(existing);
            Auction savedAuction = auctionRepository.save(existing);

           
            if ("CANCELLED".equals(auction.getStatus())) {
                List<AuctionLot> lots = auctionLotRepository.findByAuctionId(auction.getAuctionId());
                for (AuctionLot lot : lots) {
                    if (!"WITHDRAWN".equals(lot.getStatus()) && !"SOLD".equals(lot.getStatus())) {
                        lot.setStatus("WITHDRAWN");
                        CommonUtil.setModifiedOn(lot);
                    }
                }
                auctionLotRepository.saveAll(lots);
            }

            return savedAuction;
        } else {
            throw new IllegalArgumentException("Auction not found with id: " + auction.getAuctionId());
        }
    } catch (IllegalArgumentException e) {
        throw e;
    } catch (Exception e) {
        logger.error("Error updating auction", e);
        throw new RuntimeException("Error updating auction", e);
    }
}
/**
	 * Get all auctions for organization
	 */
	public List<Auction> getAllAuctions() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			// if (user != null) {
			// 	return auctionRepository.findByOrderByScheduledDateDesc();
			// }
			 if (user != null) {
            List<Auction> auctions = auctionRepository.findByOrderByScheduledDateDesc();
            auctions.forEach(this::refreshAuctionStatus);
            return auctions;
       		 }
		} catch (Exception e) {
			logger.error("Error getting auctions", e);
		}
		return null;
	}

	/**
	 * Get auction by ID
	 */
	public Auction getAuctionById(String auctionId) {
		try {
			Optional<Auction> optional = auctionRepository.findById(auctionId);
			 if (optional.isPresent()) {
            Auction auction = optional.get();
            refreshAuctionStatus(auction);
            return auction;
        }
		} catch (Exception e) {
			logger.error("Error getting auction by id: " + auctionId, e);
		}
		return null;
	}

	/**
	 * Add lot to auction
	 */
	// public AuctionLot addLotToAuction(String auctionId, AuctionLot lot) {
	// 	try {
	// 		Optional<Auction> auctionOptional = auctionRepository.findById(auctionId);
	// 		if (auctionOptional.isPresent()) {
	// 			lot.setAuctionId(auctionId);
	// 			lot.setLotId(CommonUtil.getID("LOT", auctionLotRepository.count()));
	// 			if (lot.getStatus() == null || lot.getStatus().isEmpty()) {
	// 				lot.setStatus("PENDING");
	// 			}
	// 			CommonUtil.setCreatedOn(lot);
	// 			return auctionLotRepository.save(lot);
	// 		}
	// 	} catch (Exception e) {
	// 		logger.error("Error adding lot to auction", e);
	// 	}
	// 	return null;
	// }
public AuctionLot addLotToAuction(String auctionId, AuctionLot lot) {
    try {
        Optional<Auction> auctionOptional = auctionRepository.findById(auctionId);
        if (auctionOptional.isPresent()) {

            if (lot.getAssetId() != null &&
                auctionLotRepository.existsByAuctionIdAndAssetId(auctionId, lot.getAssetId())) {
                throw new IllegalArgumentException(
                    "This asset (assetId: " + lot.getAssetId() + ") is already added to auction " + auctionId);
            }

            lot.setAuctionId(auctionId);
            lot.setLotId(CommonUtil.getID("LOT", auctionLotRepository.count()));
            if (lot.getStatus() == null || lot.getStatus().isEmpty()) {
                lot.setStatus("PENDING");
            }
            CommonUtil.setCreatedOn(lot);
            return auctionLotRepository.save(lot);
        } else {
            throw new IllegalArgumentException("Auction not found with id: " + auctionId);
        }
    } catch (IllegalArgumentException e) {
        throw e;
    } catch (Exception e) {
        logger.error("Error adding lot to auction", e);
        throw new RuntimeException("Error adding lot to auction", e);
    }
}
	/**
	 * Get all lots for an auction
	 */
	public List<AuctionLot> getAuctionLots(String auctionId) {
		try {
			return auctionLotRepository.findByAuctionId(auctionId);
		} catch (Exception e) {
			logger.error("Error getting auction lots", e);
		}
		return null;
	}

	/**
	 * Update lot
	 */
	public AuctionLot updateLot(AuctionLot lot) {
		try {
			Optional<AuctionLot> optional = auctionLotRepository.findById(lot.getLotId());
			if (optional.isPresent()) {
				AuctionLot existing = optional.get();
				existing.setLotNumber(lot.getLotNumber());
				// existing.setAssetId(lot.getAssetId());
				existing.setStartingBid(lot.getStartingBid());
				existing.setReservePrice(lot.getReservePrice());
				existing.setCurrentBid(lot.getCurrentBid());
				existing.setStatus(lot.getStatus());
				existing.setDescription(lot.getDescription());
				existing.setNotes(lot.getNotes());
				CommonUtil.setModifiedOn(existing);
				return auctionLotRepository.save(existing);
			}
		} catch (Exception e) {
			logger.error("Error updating lot", e);
		}
		return null;
	}

	/**
	 * Complete auction
	 */
	// public Auction completeAuction(String auctionId) {
	// 	try {
	// 		Optional<Auction> optional = auctionRepository.findById(auctionId);
	// 		if (optional.isPresent()) {
	// 			Auction auction = optional.get();
	// 			auction.setStatus("COMPLETED");
	// 			CommonUtil.setModifiedOn(auction);
	// 			return auctionRepository.save(auction);
	// 		}
	// 	} catch (Exception e) {
	// 		logger.error("Error completing auction", e);
	// 	}
	// 	return null;
	// }
public Auction completeAuction(String auctionId) {
    try {
        Optional<Auction> optional = auctionRepository.findById(auctionId);
        if (optional.isPresent()) {
            Auction auction = optional.get();
            auction.setStatus("COMPLETED");
            CommonUtil.setModifiedOn(auction);
            Auction savedAuction = auctionRepository.save(auction);

           
            List<AuctionLot> lots = auctionLotRepository.findByAuctionId(auctionId);
            for (AuctionLot lot : lots) {
                String currentStatus = lot.getStatus();
                if ("ACTIVE".equals(currentStatus) || "PENDING".equals(currentStatus)) {
                    lot.setStatus("UNSOLD");
                    CommonUtil.setModifiedOn(lot);
                }
               
            }
            auctionLotRepository.saveAll(lots);

            return savedAuction;
        } else {
            throw new IllegalArgumentException("Auction not found with id: " + auctionId);
        }
    } catch (IllegalArgumentException e) {
        throw e;
    } catch (Exception e) {
        logger.error("Error completing auction", e);
        throw new RuntimeException("Error completing auction", e);
    }
}
	/**
	 * Update auction status
	 */
	public Auction updateAuctionStatus(String auctionId, String status) {
		try {
			Optional<Auction> optional = auctionRepository.findById(auctionId);
			if (optional.isPresent()) {
				Auction auction = optional.get();
				auction.setStatus(status);
				CommonUtil.setModifiedOn(auction);
				return auctionRepository.save(auction);
			}
		} catch (Exception e) {
			logger.error("Error updating auction status", e);
		}
		return null;
	}

	public Result<Auction> deleteAuction(String auctionId) {
    Result<Auction> result = new Result<>();
    try {
        Optional<Auction> optional = auctionRepository.findById(auctionId);
        if (optional.isPresent()) {
            Auction auction = optional.get();
            if ("INACTIVE".equals(auction.getStatus())) {
                auction.setStatus("SCHEDULED");
                result.setMessage("Auction Activated Successfully");
            } else {
                auction.setStatus("INACTIVE");
                result.setMessage("Auction Deactivated Successfully");
            }
            CommonUtil.setModifiedOn(auction);
            auctionRepository.save(auction);
            result.setCode(StringIteration.SUCCESS_CODE);
            result.setData(auction);
        } else {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Auction not found");
        }
    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Error deleting auction: " + e.getMessage());
        logger.error("Error deleting auction", e);
    }
    return result;
}

	public Page<Auction> auctionPagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return auctionRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return auctionRepository.findAllPages(pageable);
	    }
	}

	public void refreshAuctionStatus(Auction auction) {
    try {
        // Don't override terminal/manual statuses
        if ("CANCELLED".equals(auction.getStatus()) || "COMPLETED".equals(auction.getStatus())) {
            return;
        }
        if (auction.getScheduledDate() == null || auction.getStartTime() == null || auction.getEndTime() == null) {
            return;
        }

        LocalDate schedDate = auction.getScheduledDate().toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        LocalTime start = LocalTime.parse(auction.getStartTime());   // "16:16"
        LocalTime end = LocalTime.parse(auction.getEndTime());       // "17:00"

        LocalDateTime startDateTime = LocalDateTime.of(schedDate, start);
        LocalDateTime endDateTime = LocalDateTime.of(schedDate, end);
        LocalDateTime now = LocalDateTime.now();

        String newStatus;
        if (now.isBefore(startDateTime)) {
            newStatus = "SCHEDULED";
        } else if (!now.isAfter(endDateTime)) {
            newStatus = "IN_PROGRESS";
        } else {
            newStatus = "COMPLETED";
        }

        if (!newStatus.equals(auction.getStatus())) {
            auction.setStatus(newStatus);
            auctionRepository.save(auction);
        }
    } catch (Exception e) {
        logger.error("Error refreshing auction status for auctionId={}", auction.getAuctionId(), e);
    }
}

@Scheduled(fixedRate = 60000) 
public void refreshAllAuctionStatuses() {
    try {
        List<Auction> activeAuctions = auctionRepository.findByStatusIn(List.of("SCHEDULED", "IN_PROGRESS"));
        for (Auction auction : activeAuctions) {
            refreshAuctionStatus(auction);
        }
    } catch (Exception e) {
        logger.error("Error in scheduled auction status refresh", e);
    }
}
}
