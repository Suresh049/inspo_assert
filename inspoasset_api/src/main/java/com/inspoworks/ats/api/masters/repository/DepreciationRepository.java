package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Depreciation;

@Repository
public interface DepreciationRepository extends BaseRepository<Depreciation, String>{
	
//	@Query("SELECT * FROM tbl_depreciation dp WHERE dp.assetId = :assetId AND dp.year = :year ")
	Depreciation findByAssetIdAndYear(String assetId, String lastyear);
	
 	List<Depreciation> findByAssetId(String assetId);
	void deleteByAssetId(String assetId);

}
