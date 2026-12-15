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
import com.inspoworks.ats.api.masters.model.Auction;
import com.inspoworks.ats.api.masters.model.AuctionLot;
import com.inspoworks.ats.api.masters.service.AuctionService;
import com.inspoworks.ats.api.model.Asset;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1/auction")
public class AuctionController {

	@Autowired
	private AuctionService auctionService;

	@PostMapping
	public Result<Auction> createAuction(@RequestBody Auction auction) {
		Result<Auction> result = new Result<>();
		try {
			Auction created = auctionService.createAuction(auction);
			if (created != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(created);
				result.setMessage("Auction created successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to create auction");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error creating auction: " + e.getMessage());
		}
		return result;
	}

	@PutMapping
public Result<Auction> updateAuction(@RequestBody Auction auction) {
    Result<Auction> result = new Result<>();
    try {
        Auction updated = auctionService.updateAuction(auction);
        if (updated != null) {
            result.setCode(StringIteration.SUCCESS_CODE);
            result.setData(updated);
            result.setMessage("Auction updated successfully");
        } else {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Failed to update auction");
        }
    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Error updating auction: " + e.getMessage());
    }
    return result;
}

	@GetMapping
	public Result<List<Auction>> getAllAuctions() {
		Result<List<Auction>> result = new Result<>();
		try {
			List<Auction> auctions = auctionService.getAllAuctions();
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(auctions);
			result.setMessage("Auctions retrieved successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving auctions: " + e.getMessage());
		}
		return result;
	}

	@GetMapping("/{auctionId}")
	public Result<Auction> getAuctionById(@PathVariable String auctionId) {
		Result<Auction> result = new Result<>();
		try {
			Auction auction = auctionService.getAuctionById(auctionId);
			if (auction != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(auction);
				result.setMessage("Auction retrieved successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Auction not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving auction: " + e.getMessage());
		}
		return result;
	}

	// @PostMapping("/{auctionId}/lot")
	// public Result<AuctionLot> addLotToAuction(@PathVariable String auctionId, @RequestBody AuctionLot lot) {
	// 	Result<AuctionLot> result = new Result<>();
	// 	try {
	// 		AuctionLot created = auctionService.addLotToAuction(auctionId, lot);
	// 		if (created != null) {
	// 			result.setCode(StringIteration.SUCCESS_CODE);
	// 			result.setData(created);
	// 			result.setMessage("Lot added to auction successfully");
	// 		} else {
	// 			result.setCode(StringIteration.ERROR_CODE1);
	// 			result.setMessage("Failed to add lot to auction");
	// 		}
	// 	} catch (Exception e) {
	// 		result.setCode(StringIteration.ERROR_CODE1);
	// 		result.setMessage("Error adding lot to auction: " + e.getMessage());
	// 	}
	// 	return result;
	// }
@PostMapping("/{auctionId}/lot")
public Result<AuctionLot> addLotToAuction(@PathVariable String auctionId, @RequestBody AuctionLot lot) {
    Result<AuctionLot> result = new Result<>();
    try {
        AuctionLot created = auctionService.addLotToAuction(auctionId, lot);
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setData(created);
        result.setMessage("Lot added to auction successfully");
    } catch (IllegalArgumentException e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(e.getMessage());
    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Error adding lot to auction: " + e.getMessage());
    }
    return result;
}
	
	@GetMapping("/{auctionId}/lots")
	public Result<List<AuctionLot>> getAuctionLots(@PathVariable String auctionId) {
		Result<List<AuctionLot>> result = new Result<>();
		try {
			List<AuctionLot> lots = auctionService.getAuctionLots(auctionId);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(lots);
			result.setMessage("Auction lots retrieved successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving auction lots: " + e.getMessage());
		}
		return result;
	}

	@PutMapping("/lot/{lotId}")
	public Result<AuctionLot> updateLot(@PathVariable String lotId, @RequestBody AuctionLot lot) {
		Result<AuctionLot> result = new Result<>();
		try {
			lot.setLotId(lotId);
			AuctionLot updated = auctionService.updateLot(lot);
			if (updated != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(updated);
				result.setMessage("Lot updated successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to update lot");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating lot: " + e.getMessage());
		}
		return result;
	}

	// @PostMapping("/{auctionId}/complete")
	// public Result<Auction> completeAuction(@PathVariable String auctionId) {
	// 	Result<Auction> result = new Result<>();
	// 	try {
	// 		Auction auction = auctionService.completeAuction(auctionId);
	// 		if (auction != null) {
	// 			result.setCode(StringIteration.SUCCESS_CODE);
	// 			result.setData(auction);
	// 			result.setMessage("Auction completed successfully");
	// 		} else {
	// 			result.setCode(StringIteration.ERROR_CODE1);
	// 			result.setMessage("Failed to complete auction");
	// 		}
	// 	} catch (Exception e) {
	// 		result.setCode(StringIteration.ERROR_CODE1);
	// 		result.setMessage("Error completing auction: " + e.getMessage());
	// 	}
	// 	return result;
	// }

	@PostMapping("/{auctionId}/complete")
public Result<Auction> completeAuction(@PathVariable String auctionId) {
    Result<Auction> result = new Result<>();
    try {
        Auction auction = auctionService.completeAuction(auctionId);
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setData(auction);
        result.setMessage("Auction completed successfully");
    } catch (IllegalArgumentException e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(e.getMessage());
    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Error completing auction: " + e.getMessage());
    }
    return result;
}
	@DeleteMapping("/{auctionId}")
	public Result<Auction> deleteAuction(@PathVariable String auctionId) {
		return auctionService.deleteAuction(auctionId);
	}

	@PostMapping("/page")
	public Page<Auction> auctionPagination(@RequestBody PageRequestData t) {

		return auctionService.auctionPagination(t);
	}
}
