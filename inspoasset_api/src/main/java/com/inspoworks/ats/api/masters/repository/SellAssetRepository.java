package com.inspoworks.ats.api.masters.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.SellAsset;

@Repository
public interface SellAssetRepository extends BaseRepository<SellAsset, String>{
	@Query(value = "select r.* from tbl_sell_asset r where r.asset_id=?1", nativeQuery = true)
	SellAsset findByAssetId(String assetId);

}
