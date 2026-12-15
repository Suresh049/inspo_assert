package com.inspoworks.ats.api.masters.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.DonateAsset;

@Repository
public interface DonateAssetRepository extends BaseRepository<DonateAsset, String>{

	@Query(value ="select d.* from tbl_donate_asset d where d.asset_id=?1", nativeQuery = true)
	DonateAsset findByAssetId(String assetId);

}
