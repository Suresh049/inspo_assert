package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetOwnership;

@Repository
public interface AssetOwnershipRepository extends BaseRepository<AssetOwnership, String> {

	List<AssetOwnership> findByAssetIdOrderByOwnershipStartDateDesc(String assetId);

	AssetOwnership findByAssetIdAndIsCurrent(String assetId, Boolean isCurrent);

	List<AssetOwnership> findByOwnerId(String ownerId);

	List<AssetOwnership> findByLegalStatus(String legalStatus);

	List<AssetOwnership> findByOwnershipType(String ownershipType);

}
