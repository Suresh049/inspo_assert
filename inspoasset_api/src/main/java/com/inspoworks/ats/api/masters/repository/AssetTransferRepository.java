package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetTransfer;


@Repository
public interface AssetTransferRepository extends BaseRepository<AssetTransfer, String>{

	@Query("SELECT a FROM AssetTransfer a WHERE " +
		       "LOWER(a.transferId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.organization) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.branchFrom) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.branchTo) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.status) LIKE LOWER(CONCAT('%', :search, '%')) " + 
		       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	Page<AssetTransfer> findBySearchData(String search, Pageable pageable);

	@Query("SELECT a FROM AssetTransfer a ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	Page<AssetTransfer> findAllPages(Pageable pageable);
List<AssetTransfer> findByStatusNot(String status);

}
