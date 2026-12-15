package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetState;

@Repository
public interface AssetStateRepository extends BaseRepository<AssetState, String> {

	List<AssetState> findByAssetState(String assetState);

	@Query(value = "SELECT aa.* FROM tbl_asset_state aa WHERE aa.asset_state_id = ?1 ", nativeQuery = true)
	AssetState findByAssetStateId(String assetState);

	List<AssetState> findByAssetStateIgnoreCase(String assetState);
List<AssetState> findByAssetStateIgnoreCaseAndStatusIgnoreCase(String assetState, String status);
	@Query("SELECT a FROM AssetState a WHERE " +
       "a.status != 'DELETE' AND (" +
       "LOWER(a.assetStateId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.assetState) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.assetStateDescription) LIKE LOWER(CONCAT('%', :search, '%')))" +
       " ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<AssetState> findBySearchData(@Param("search") String search, Pageable pageable);

	// @Query("SELECT a FROM AssetState a ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	// Page<AssetState> findAllPages(Pageable pageable);
	@Query("SELECT a FROM AssetState a WHERE a.status != 'DELETE' " +
		"ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	Page<AssetState> findAllPages(Pageable pageable);

	List<AssetState> findByStatusNot(String status);

	List<AssetState> findByStatusIgnoreCase(String status);
}
