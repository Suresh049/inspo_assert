package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.Bid;
import com.inspoworks.ats.api.masters.service.BidService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1/auction/lot")
public class BidController {

	@Autowired
	private BidService bidService;

	/**
	 * Place a bid on a lot
	 */
	@PostMapping("/{lotId}/bid")
	public Result<Bid> placeBid(@PathVariable String lotId, @RequestBody Bid bid) {
		Result<Bid> result = new Result<>();
		try {
			Bid placedBid = bidService.placeBid(lotId, bid);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(placedBid);
			result.setMessage("Bid placed successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
		}
		return result;
	}

	/**
	 * Get all bids for a lot
	 */
	@GetMapping("/{lotId}/bids")
	public Result<List<Bid>> getBidsForLot(@PathVariable String lotId) {
		Result<List<Bid>> result = new Result<>();
		try {
			List<Bid> bids = bidService.getBidsForLot(lotId);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(bids);
			result.setMessage("Bids retrieved successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving bids: " + e.getMessage());
		}
		return result;
	}

	/**
	 * Get winning bid for a lot
	 */
	@GetMapping("/{lotId}/winning-bid")
	public Result<Bid> getWinningBid(@PathVariable String lotId) {
		Result<Bid> result = new Result<>();
		try {
			Bid winningBid = bidService.getWinningBid(lotId);
			if (winningBid != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(winningBid);
				result.setMessage("Winning bid retrieved successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("No winning bid found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving winning bid: " + e.getMessage());
		}
		return result;
	}

	/**
	 * Withdraw a bid
	 */
	@PutMapping("/bid/{bidId}/withdraw")
	public Result<Bid> withdrawBid(@PathVariable String bidId) {
		Result<Bid> result = new Result<>();
		try {
			Bid withdrawnBid = bidService.withdrawBid(bidId);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(withdrawnBid);
			result.setMessage("Bid withdrawn successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
		}
		return result;
	}

}
