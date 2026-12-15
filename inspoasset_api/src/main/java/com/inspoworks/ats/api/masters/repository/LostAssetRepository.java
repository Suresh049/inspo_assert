package com.inspoworks.ats.api.masters.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.LostAsset;

@Repository
public interface LostAssetRepository extends BaseRepository<LostAsset, String>{

	@Query(value = "select r.* from tbl_lost_asset r where r.asset_id=?1", nativeQuery = true)
	LostAsset findByAssetId(String assetId);

}
