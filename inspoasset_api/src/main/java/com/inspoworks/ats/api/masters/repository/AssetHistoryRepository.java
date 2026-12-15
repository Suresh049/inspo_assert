package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetHistory;

@Repository
public interface AssetHistoryRepository extends BaseRepository<AssetHistory, String> {
	
 	List<AssetHistory> findByAssetId(String assetId);

}
