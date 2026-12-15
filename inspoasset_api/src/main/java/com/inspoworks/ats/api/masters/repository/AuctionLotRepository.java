package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AuctionLot;

@Repository
public interface AuctionLotRepository extends BaseRepository<AuctionLot, String> {

	List<AuctionLot> findByAuctionId(String auctionId);

	List<AuctionLot> findByAuctionIdAndStatus(String auctionId, String status);

	List<AuctionLot> findByAssetId(String assetId);

	AuctionLot findByAuctionIdAndLotNumber(String auctionId, String lotNumber);
	boolean existsByAuctionIdAndAssetId(String auctionId, String assetId);

}
