package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Bid;
import com.inspoworks.ats.api.masters.model.Bidder;

@Repository
public interface BidRepository extends BaseRepository<Bid, String> {

	List<Bid> findByLotId(String lotId);

	List<Bid> findByBidderId(String bidderId);

	List<Bid> findByLotIdOrderByBidAmountDesc(String lotId);

	List<Bid> findByLotIdAndStatus(String lotId, String status);

	Bid findTopByLotIdOrderByBidAmountDesc(String lotId);

	@Query("SELECT b FROM Bidder b WHERE " +
	           "b.status <> 'INACTIVE' AND (" +
		       "LOWER(b.bidderId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(b.bidderNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(b.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(b.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
			   "LOWER(CONCAT(b.firstName, ' ', b.lastName)) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(b.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(b.phone) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(b.address) LIKE LOWER(CONCAT('%', :search, '%')) OR " + 
		       "LOWER(b.status) LIKE LOWER(CONCAT('%', :search, '%'))OR " +
       		   "LOWER(b.complianceStatus) LIKE LOWER(CONCAT('%', :search, '%'))) "+ 
		       "ORDER BY COALESCE(b.modifiedOn, b.createdOn) DESC")
	Page<Bidder> findBySearchData(String search, Pageable pageable);

	// @Query("SELECT b FROM Bidder b ORDER BY COALESCE(b.modifiedOn, b.createdOn) DESC")
	// Page<Bidder> findAllPages(Pageable pageable);
	@Query("SELECT b FROM Bidder b WHERE b.status <> 'INACTIVE' " +
			"ORDER BY COALESCE(b.modifiedOn, b.createdOn) DESC")
	Page<Bidder> findAllPages(Pageable pageable);

}
