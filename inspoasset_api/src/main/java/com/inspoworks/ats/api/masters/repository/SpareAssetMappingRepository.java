package com.inspoworks.ats.api.masters.repository;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.SpareAssetMapping;
import java.util.List;

@Repository
public interface SpareAssetMappingRepository extends BaseRepository<SpareAssetMapping, String>{

	// SpareAssetMapping findByAssetId(String assetId);
	 List<SpareAssetMapping> findByAssetId(String assetId);
	SpareAssetMapping findBySpareId(String assetId);
	SpareAssetMapping findBySpareIdAndAssetId(String spareId, String assetId);
	boolean existsBySpareId(String spareId);

}
