package com.inspoworks.ats.api.repository;

import com.inspoworks.ats.api.model.AssetService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AssetServiceRepository extends JpaRepository<AssetService, String> {
    List<AssetService> findByAssetId(String assetId);
}