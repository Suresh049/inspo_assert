package com.inspoworks.ats.api.masters.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.DisposeAsset;

@Repository
public interface DisposeAssetRepository extends BaseRepository<DisposeAsset, String>{
	@Query(value = "select r.* from tbl_dispose_asset r where r.asset_id=?1", nativeQuery = true)
	DisposeAsset findByAssetId(String assetId);

}
