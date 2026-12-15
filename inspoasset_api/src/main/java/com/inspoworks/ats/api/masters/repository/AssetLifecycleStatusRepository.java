package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetLifecycleStatus;

@Repository
public interface AssetLifecycleStatusRepository extends BaseRepository<AssetLifecycleStatus, String> {

	List<AssetLifecycleStatus> findByAssetIdOrderByStatusChangeDateDesc(String assetId);

	List<AssetLifecycleStatus> findByToStatus(String status);

	List<AssetLifecycleStatus> findByAssetIdAndToStatus(String assetId, String status);

}
