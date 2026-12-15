package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Auction;
import com.inspoworks.ats.api.masters.model.Bidder;

@Repository
public interface AuctionRepository extends BaseRepository<Auction, String> {

	List<Auction> findByStatus(String status);
   
	List<Auction> findByOrderByScheduledDateDesc();

	@Query("SELECT a FROM Auction a WHERE " +
	           "a.status <> 'INACTIVE' AND (" +
		       "LOWER(a.auctionId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.auctionNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.auctionName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.startTime) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.endTime) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.location) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.status) LIKE LOWER(CONCAT('%', :search, '%')) OR " + 
		       "LOWER(a.notes) LIKE LOWER(CONCAT('%', :search, '%'))) " + 
		       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	Page<Auction> findBySearchData(String search, Pageable pageable);

	// @Query("SELECT a FROM Auction a ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	// Page<Auction> findAllPages(Pageable pageable);

	@Query("SELECT a FROM Auction a WHERE a.status <> 'INACTIVE' " +
			"ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	Page<Auction> findAllPages(Pageable pageable);
	List<Auction> findByStatusIn(List<String> statuses);

}
