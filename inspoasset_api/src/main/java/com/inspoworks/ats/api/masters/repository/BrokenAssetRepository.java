package com.inspoworks.ats.api.masters.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.BrokenAsset;

@Repository
public interface BrokenAssetRepository extends BaseRepository<BrokenAsset, String>{
	@Query(value = "select r.* from tbl_broken_asset r where r.asset_id=?1", nativeQuery = true)
	BrokenAsset findByAssetId(String assetId);

}
