package com.inspoworks.ats.api.masters.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.RepairAsset;

@Repository
public interface RepairAssetRepository extends BaseRepository<RepairAsset, String>{

	@Query(value = "select r.* from tbl_repair_asset r where r.asset_id=?1", nativeQuery = true)
	RepairAsset findByAssetId(String assetId);

}
