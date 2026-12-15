package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Bid;
import com.inspoworks.ats.api.masters.model.Bidder;
import com.inspoworks.ats.api.masters.model.BidderCompliance;
import com.inspoworks.ats.api.masters.service.BidService;
import com.inspoworks.ats.api.masters.service.BidderService;
import com.inspoworks.ats.api.masters.service.EligibilityResult;
import com.inspoworks.ats.api.model.Asset;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1/bidder")
public class BidderController {

	@Autowired
	private BidderService bidderService;

	@Autowired
	private BidService bidService;

	@PostMapping
	public Result<Bidder> registerBidder(@RequestBody Bidder bidder) {
		Result<Bidder> result = new Result<>();
		try {
			Bidder registered = bidderService.registerBidder(bidder);
			if (registered != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(registered);
				result.setMessage("Bidder registered successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to register bidder");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error registering bidder: " + e.getMessage());
		}
		return result;
	}

	@GetMapping
	public Result<List<Bidder>> getAllBidders() {
		Result<List<Bidder>> result = new Result<>();
		try {
			List<Bidder> bidders = bidderService.getAllBidders();
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(bidders);
			result.setMessage("Bidders retrieved successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving bidders: " + e.getMessage());
		}
		return result;
	}

	@GetMapping("/{bidderId}")
	public Result<Bidder> getBidderById(@PathVariable String bidderId) {
		Result<Bidder> result = new Result<>();
		try {
			Bidder bidder = bidderService.getBidderById(bidderId);
			if (bidder != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(bidder);
				result.setMessage("Bidder retrieved successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Bidder not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving bidder: " + e.getMessage());
		}
		return result;
	}

	@PutMapping
	public Result<Bidder> updateBidder(@RequestBody Bidder bidder) {
		Result<Bidder> result = new Result<>();
		try {
			Bidder updated = bidderService.updateBidder(bidder);
			if (updated != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(updated);
				result.setMessage("Bidder updated successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to update bidder");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating bidder: " + e.getMessage());
		}
		return result;
	}

	@PostMapping("/{bidderId}/compliance")
	public Result<BidderCompliance> addComplianceCheck(@PathVariable String bidderId,
			@RequestBody BidderCompliance compliance) {
		Result<BidderCompliance> result = new Result<>();
		try {
			BidderCompliance saved = bidderService.addComplianceCheck(bidderId, compliance);
			if (saved != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(saved);
				result.setMessage("Compliance check added successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to add compliance check");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error adding compliance check: " + e.getMessage());
		}
		return result;
	}

	@PutMapping("/{bidderId}/compliance/{complianceId}")
public Result<BidderCompliance> updateComplianceCheck(@PathVariable String bidderId,
        @PathVariable String complianceId, @RequestBody BidderCompliance compliance) {
    Result<BidderCompliance> result = new Result<>();
    try {
        BidderCompliance updated = bidderService.updateComplianceCheck(bidderId, complianceId, compliance);
        if (updated != null) {
            result.setCode(StringIteration.SUCCESS_CODE);
            result.setData(updated);
            result.setMessage("Compliance check updated successfully");
        } else {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Failed to update compliance check");
        }
    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Error updating compliance check: " + e.getMessage());
    }
    return result;
}
	@GetMapping("/{bidderId}/compliance")
	public Result<List<BidderCompliance>> getComplianceHistory(@PathVariable String bidderId) {
		Result<List<BidderCompliance>> result = new Result<>();
		try {
			List<BidderCompliance> history = bidderService.getComplianceHistory(bidderId);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(history);
			result.setMessage("Compliance history retrieved successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving compliance history: " + e.getMessage());
		}
		return result;
	}

	// @PostMapping("/{bidderId}/checkEligibility")
	// public Result<Boolean> checkBidderEligibility(@PathVariable String bidderId) {
	// 	Result<Boolean> result = new Result<>();
	// 	try {
	// 		boolean eligible = bidderService.checkBidderEligibility(bidderId);
	// 		result.setCode(StringIteration.SUCCESS_CODE);
	// 		result.setData(eligible);
	// 		result.setMessage(eligible ? "Bidder is eligible to bid" : "Bidder is not eligible to bid");
	// 	} catch (Exception e) {
	// 		result.setCode(StringIteration.ERROR_CODE1);
	// 		result.setMessage("Error checking bidder eligibility: " + e.getMessage());
	// 	}
	// 	return result;
	// }

	@PostMapping("/{bidderId}/checkEligibility")
public Result<Boolean> checkBidderEligibility(@PathVariable String bidderId) {
    Result<Boolean> result = new Result<>();
    try {
        EligibilityResult eligibility = bidderService.checkBidderEligibility(bidderId);
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setData(eligibility.isEligible());
        result.setMessage(eligibility.getReason());
    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Error checking bidder eligibility: " + e.getMessage());
    }
    return result;
}
	@DeleteMapping("/{bidderId}")
	public Result<Boolean> deleteBidder(@PathVariable String bidderId) {
		Result<Boolean> result = new Result<>();
		try {
			boolean deleted = bidderService.deleteBidder(bidderId);
			if (deleted) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(true);
				result.setMessage("Bidder deleted successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setData(false);
				result.setMessage("Bidder not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setData(false);
			result.setMessage("Error deleting bidder: " + e.getMessage());
		}
		return result;
	}

	/**
	 * Get all bids for a bidder
	 */
	@GetMapping("/{bidderId}/bids")
	public Result<List<Bid>> getBidsForBidder(@PathVariable String bidderId) {
		Result<List<Bid>> result = new Result<>();
		try {
			List<Bid> bids = bidService.getBidsForBidder(bidderId);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(bids);
			result.setMessage("Bids retrieved successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving bids: " + e.getMessage());
		}
		return result;
	}
	
	@PostMapping("/page")
	public Page<Bidder> bidderPagination(@RequestBody PageRequestData t) {

		return bidService.bidderPagination(t);
	}

}
