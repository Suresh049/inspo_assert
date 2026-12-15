package com.inspoworks.ats.api.masters.repository;

import java.util.List;
import java.util.Optional;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetAttributeValue;

public interface AssetAttributeValueRepository extends BaseRepository<AssetAttributeValue, Long> {

    List<AssetAttributeValue> findByAssetId(String assetId);

    List<AssetAttributeValue> findByAssetIdIn(List<String> assetIds);

    Optional<AssetAttributeValue> findByAssetIdAndAttributeDefinitionId(String assetId, String attributeDefinitionId);

    void deleteByAssetIdAndAttributeDefinitionId(String assetId, String attributeDefinitionId);
}
