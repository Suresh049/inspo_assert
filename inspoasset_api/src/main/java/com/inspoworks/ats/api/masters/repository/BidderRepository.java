package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Bidder;

@Repository
public interface BidderRepository extends BaseRepository<Bidder, String> {

	List<Bidder> findByStatus(String status);

	List<Bidder> findByEmail(String email);

	List<Bidder> findByBidderNumber(String bidderNumber);
	List<Bidder> findByPhone(String phone);

}
