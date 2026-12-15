package com.inspoworks.ats.api.masters.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Warranty;

@Repository
public interface WarrantyRepository extends BaseRepository<Warranty, String> {

	 @Query(value = "SELECT * FROM tbl_warranty w WHERE EXTRACT(DAY FROM (w.expiry_date - CURRENT_DATE)) = ?1", nativeQuery = true)
	List<Warranty> findExpiredAssetWarranty(int days);
	   List<Warranty> findByAssetId(String assetId);
	   List<Warranty> findByExpiryNotifiedFalse();
	   @Query(value = "SELECT warranty_id FROM tbl_warranty ORDER BY warranty_id DESC LIMIT 1", nativeQuery = true)
Optional<String> findMaxWarrantyId();

}
