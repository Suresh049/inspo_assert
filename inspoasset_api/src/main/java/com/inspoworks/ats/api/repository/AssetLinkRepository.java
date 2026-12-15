package com.inspoworks.ats.api.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.inspoworks.ats.api.model.AssetLink;

public interface AssetLinkRepository extends JpaRepository<AssetLink, String> {

    @Query("SELECT l FROM AssetLink l WHERE l.assetId = :assetId OR l.linkedAssetId = :assetId")
    List<AssetLink> findAllLinksForAsset(@Param("assetId") String assetId);

    AssetLink findByAssetIdAndLinkedAssetId(String assetId, String linkedAssetId);
}