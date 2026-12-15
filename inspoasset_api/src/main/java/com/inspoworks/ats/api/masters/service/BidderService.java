package com.inspoworks.ats.api.masters.service;

import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.Bidder;
import com.inspoworks.ats.api.masters.model.BidderCompliance;
import com.inspoworks.ats.api.masters.repository.BidderComplianceRepository;
import com.inspoworks.ats.api.masters.repository.BidderRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import java.time.LocalDate;

@Service
public class BidderService {

	private Logger logger = LogManager.getLogger(BidderService.class);

	@Autowired
	private BidderRepository bidderRepository;

	@Autowired
	private BidderComplianceRepository complianceRepository;

	@Autowired
	private UserRepository userRepository;

	/**
	 * Register a new bidder
	 */
	public Bidder registerBidder(Bidder bidder) {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				// Check for duplicate email
				List<Bidder> existingByEmail = bidderRepository.findByEmail(bidder.getEmail());
				if (!existingByEmail.isEmpty()) {
					throw new RuntimeException("Bidder with email already exists");
				}
 			if (bidder.getPhone() != null && !bidder.getPhone().isEmpty()) {
                List<Bidder> existingByPhone = bidderRepository.findByPhone(bidder.getPhone());
                if (!existingByPhone.isEmpty()) {
                    throw new RuntimeException("Bidder with phone number already exists");
                }
            }
				bidder.setBidderId(CommonUtil.getID("BDR", bidderRepository.count()));
				if (bidder.getBidderNumber() == null || bidder.getBidderNumber().isEmpty()) {
					bidder.setBidderNumber("BDR-" + new Date().getTime());
				}
				if (bidder.getRegistrationDate() == null) {
					bidder.setRegistrationDate(null);
				}
				if (bidder.getStatus() == null || bidder.getStatus().isEmpty()) {
					bidder.setStatus("ACTIVE");
				}
				if (bidder.getComplianceStatus() == null || bidder.getComplianceStatus().isEmpty()) {
					bidder.setComplianceStatus("PENDING");
				}
				CommonUtil.setCreatedOn(bidder);
				return bidderRepository.save(bidder);
			}
		} catch (Exception e) {
			logger.error("Error registering bidder", e);
			throw e;
		}
		throw new RuntimeException("Failed to register bidder: User not found");
	}

	/**
	 * Get all bidders for organization
	 */
	public List<Bidder> getAllBidders() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<Bidder> bidders = bidderRepository.findAll();
				if (bidders != null) {
					return bidders.stream()
							.sorted(Comparator.comparing(Bidder::getRegistrationDate, Comparator.nullsLast(Comparator.reverseOrder())))
							.collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error("Error getting bidders", e);
		}
		return List.of();
	}

	/**
	 * Get bidder by ID
	 */
	public Bidder getBidderById(String bidderId) {
		try {
			Optional<Bidder> optional = bidderRepository.findById(bidderId);
			if (optional.isPresent()) {
				return optional.get();
			}
		} catch (Exception e) {
			logger.error("Error getting bidder by id: " + bidderId, e);
			throw e;
		}
		return null;
	}

	/**
	 * Add compliance check for bidder
	 */
	public BidderCompliance addComplianceCheck(String bidderId, BidderCompliance compliance) {
		try {
			Optional<Bidder> bidderOptional = bidderRepository.findById(bidderId);
			if (bidderOptional.isPresent()) {
				 List<BidderCompliance> existingChecks = complianceRepository.findByBidderIdAndCheckType(
							bidderId, compliance.getCheckType());
					if (!existingChecks.isEmpty()) {
						throw new RuntimeException(
							"Compliance check of type '" + compliance.getCheckType() + "' already exists for bidder: " + bidderId);
					}

				compliance.setBidderId(bidderId);
				compliance.setComplianceId(CommonUtil.getID("COM", complianceRepository.count()));
				if (compliance.getCheckDate() == null) {
					compliance.setCheckDate(new Date());
				}
				if (compliance.getStatus() == null || compliance.getStatus().isEmpty()) {
					compliance.setStatus("PENDING");
				}
				// Set verifiedBy if not provided
				if (compliance.getVerifiedBy() == null || compliance.getVerifiedBy().isEmpty()) {
					compliance.setVerifiedBy(SecurityUtil.getUserName());
				}
				CommonUtil.setCreatedOn(compliance);
				BidderCompliance saved = complianceRepository.save(compliance);

				// Update bidder compliance status based on all compliance checks
				updateBidderComplianceStatus(bidderId);

				return saved;
			} else {
				throw new RuntimeException("Bidder not found with id: " + bidderId);
			}
		} catch (Exception e) {
			logger.error("Error adding compliance check", e);
			throw e;
		}
	}

	public BidderCompliance updateComplianceCheck(String bidderId, String complianceId, BidderCompliance compliance) {
    try {
        Optional<Bidder> bidderOptional = bidderRepository.findById(bidderId);
        if (!bidderOptional.isPresent()) {
            throw new RuntimeException("Bidder not found with id: " + bidderId);
        }

        Optional<BidderCompliance> existingOptional = complianceRepository.findById(complianceId);
        if (!existingOptional.isPresent()) {
            throw new RuntimeException("Compliance check not found with id: " + complianceId);
        }

        BidderCompliance existing = existingOptional.get();

       
        if (!existing.getBidderId().equals(bidderId)) {
            throw new RuntimeException("Compliance check does not belong to bidder: " + bidderId);
        }

        
        if (compliance.getCheckType() != null && !compliance.getCheckType().isEmpty()) {
            List<BidderCompliance> duplicates = complianceRepository
                    .findByBidderIdAndCheckTypeAndComplianceIdNot(bidderId, compliance.getCheckType(), complianceId);
            if (!duplicates.isEmpty()) {
                throw new RuntimeException(
                    "Compliance check of type '" + compliance.getCheckType() + "' already exists for bidder: " + bidderId);
            }
            existing.setCheckType(compliance.getCheckType());
        }

        if (compliance.getCheckDate() != null) {
            existing.setCheckDate(compliance.getCheckDate());
        }
        if (compliance.getStatus() != null && !compliance.getStatus().isEmpty()) {
            existing.setStatus(compliance.getStatus());
        }
        if (compliance.getExpiryDate() != null) {
            existing.setExpiryDate(compliance.getExpiryDate());
        }
        if (compliance.getVerifiedBy() != null && !compliance.getVerifiedBy().isEmpty()) {
            existing.setVerifiedBy(compliance.getVerifiedBy());
        }
        if (compliance.getNotes() != null) {
            existing.setNotes(compliance.getNotes());
        }

        CommonUtil.setModifiedOn(existing);
        BidderCompliance saved = complianceRepository.save(existing);

       
        updateBidderComplianceStatus(bidderId);

        return saved;
    } catch (Exception e) {
        logger.error("Error updating compliance check", e);
        throw e;
    }
}
	/**
	 * Get compliance history for bidder
	 */
	// public List<BidderCompliance> getComplianceHistory(String bidderId) {
	// 	try {
	// 		List<BidderCompliance> history = complianceRepository.findByBidderIdOrderByCheckDateDesc(bidderId);
	// 		return history != null ? history : List.of();
	// 	} catch (Exception e) {
	// 		logger.error("Error getting compliance history", e);
	// 	}
	// 	return List.of();
	// }

	public List<BidderCompliance> getComplianceHistory(String bidderId) {
    try {
        List<BidderCompliance> history = complianceRepository.findByBidderIdOrderByCheckDateDesc(bidderId);
        if (history != null) {
            for (BidderCompliance compliance : history) {
                refreshExpiredStatus(compliance);
				if (compliance.getVerifiedBy() != null) {
                    userRepository.findById(compliance.getVerifiedBy()).ifPresent(user ->
                            compliance.setVerifiedByName(
                                    (user.getFirstName() + " " + user.getLastName()).trim()));
                }
            }
           
            updateBidderComplianceStatus(bidderId);
            return history;
        }
    } catch (Exception e) {
        logger.error("Error getting compliance history", e);
    }
    return List.of();
}

private void refreshExpiredStatus(BidderCompliance compliance) {
    if (compliance.getExpiryDate() != null
            && compliance.getExpiryDate().before(new Date())
            && !"EXPIRED".equals(compliance.getStatus())
            && !"FAILED".equals(compliance.getStatus())) {
        compliance.setStatus("EXPIRED");
        CommonUtil.setModifiedOn(compliance);
        complianceRepository.save(compliance);
    }
}
	/**
	 * Check if bidder is eligible to bid
	 */
	// public boolean checkBidderEligibility(String bidderId) {
	// 	try {
	// 		Optional<Bidder> optional = bidderRepository.findById(bidderId);
	// 		if (optional.isPresent()) {
	// 			Bidder bidder = optional.get();
	// 			// Check if bidder is active
	// 			if (!"ACTIVE".equals(bidder.getStatus())) {
	// 				return false;
	// 			}
	// 			// Check if bidder is compliant
	// 			if (!"COMPLIANT".equals(bidder.getComplianceStatus())) {
	// 				return false;
	// 			}
	// 			// Check if any compliance checks have expired
	// 			List<BidderCompliance> compliances = complianceRepository.findByBidderId(bidderId);
	// 			if (compliances != null && !compliances.isEmpty()) {
	// 				Date now = new Date();
	// 				for (BidderCompliance compliance : compliances) {
	// 					if (compliance.getExpiryDate() != null && compliance.getExpiryDate().before(now)) {
	// 						return false;
	// 					}
	// 				}
	// 			}
	// 			return true;
	// 		}
	// 	} catch (Exception e) {
	// 		logger.error("Error checking bidder eligibility", e);
	// 	}
	// 	return false;
	// }


	public EligibilityResult checkBidderEligibility(String bidderId) {
    try {
        Optional<Bidder> optional = bidderRepository.findById(bidderId);
        if (!optional.isPresent()) {
            return new EligibilityResult(false, "Bidder not found");
        }

        Bidder bidder = optional.get();

      
        if (!"ACTIVE".equals(bidder.getStatus())) {
            return new EligibilityResult(false,
                "Bidder status is '" + bidder.getStatus() + "', must be ACTIVE to bid");
        }

       
        if (!"COMPLIANT".equals(bidder.getComplianceStatus())) {
            String complianceMsg;
            if ("NON_COMPLIANT".equals(bidder.getComplianceStatus())) {
                complianceMsg = "Bidder compliance status is NON-COMPLIANT";
            } else if ("PENDING".equals(bidder.getComplianceStatus())) {
                complianceMsg = "Bidder compliance status is PENDING verification";
            } else {
                complianceMsg = "Bidder compliance status is '" + bidder.getComplianceStatus() + "', must be COMPLIANT to bid";
            }
            return new EligibilityResult(false, complianceMsg);
        }

       
        List<BidderCompliance> compliances = complianceRepository.findByBidderId(bidderId);
        if (compliances != null && !compliances.isEmpty()) {
            Date now = new Date();
            for (BidderCompliance compliance : compliances) {
                if (compliance.getExpiryDate() != null && compliance.getExpiryDate().before(now)) {
                    return new EligibilityResult(false,
                        "Compliance check '" + compliance.getCheckType() + "' expired on " + compliance.getExpiryDate());
                }
            }
        }

        return new EligibilityResult(true, "Bidder is eligible to bid");

    } catch (Exception e) {
        logger.error("Error checking bidder eligibility", e);
        return new EligibilityResult(false, "Error checking eligibility: " + e.getMessage());
    }
}
	/**
	 * Update bidder compliance status based on all compliance checks
	 */
	private void updateBidderComplianceStatus(String bidderId) {
		try {
			Optional<Bidder> optional = bidderRepository.findById(bidderId);
			if (optional.isPresent()) {
				Bidder bidder = optional.get();
				List<BidderCompliance> compliances = complianceRepository.findByBidderId(bidderId);
				
				if (compliances == null || compliances.isEmpty()) {
					bidder.setComplianceStatus("PENDING");
				} else {
					// Check if all required compliance checks are passed
					boolean allPassed = compliances.stream()
							.allMatch(c -> "PASSED".equals(c.getStatus()));
					boolean anyFailed = compliances.stream()
							.anyMatch(c -> "FAILED".equals(c.getStatus()));
					
					if (anyFailed) {
						bidder.setComplianceStatus("NON_COMPLIANT");
					} else if (allPassed) {
						bidder.setComplianceStatus("COMPLIANT");
					} else {
						bidder.setComplianceStatus("PENDING");
					}
				}
				
				CommonUtil.setModifiedOn(bidder);
				bidderRepository.save(bidder);
			}
		} catch (Exception e) {
			logger.error("Error updating bidder compliance status", e);
		}
	}

	/**
	 * Update bidder
	 */
	public Bidder updateBidder(Bidder bidder) {
		try {
			Optional<Bidder> optional = bidderRepository.findById(bidder.getBidderId());
			if (optional.isPresent()) {
				Bidder existing = optional.get();
				existing.setFirstName(bidder.getFirstName());
				existing.setLastName(bidder.getLastName());
				existing.setEmail(bidder.getEmail());
				existing.setPhone(bidder.getPhone());
				existing.setAddress(bidder.getAddress());
				existing.setStatus(bidder.getStatus());
				existing.setComplianceStatus(bidder.getComplianceStatus());
				existing.setNotes(bidder.getNotes());
				existing.setRegistrationDate(bidder.getRegistrationDate());
				CommonUtil.setModifiedOn(existing);
				return bidderRepository.save(existing);
			}
		} catch (Exception e) {
			logger.error("Error updating bidder", e);
			throw e;
		}
		return null;
	}

	/**
	 * Delete bidder
	 */
	public boolean deleteBidder(String bidderId) {
		try {
			Optional<Bidder> optional = bidderRepository.findById(bidderId);
			 if (optional.isPresent()) {
            Bidder bidder = optional.get();
            if ("INACTIVE".equals(bidder.getStatus())) {
                bidder.setStatus("ACTIVE");
            } else {
                bidder.setStatus("INACTIVE");
            }
            bidderRepository.save(bidder);
            return true;
        }
		} catch (Exception e) {
			logger.error("Error deleting bidder", e);
			throw e;
		}
		return false;
	}

	/**
	 * Update bidder compliance status
	 */
	public Bidder updateBidderComplianceStatus(String bidderId, String complianceStatus) {
		try {
			Optional<Bidder> optional = bidderRepository.findById(bidderId);
			if (optional.isPresent()) {
				Bidder bidder = optional.get();
				bidder.setComplianceStatus(complianceStatus);
				CommonUtil.setModifiedOn(bidder);
				return bidderRepository.save(bidder);
			}
		} catch (Exception e) {
			logger.error("Error updating bidder compliance status", e);
			throw e;
		}
		return null;
	}

}
