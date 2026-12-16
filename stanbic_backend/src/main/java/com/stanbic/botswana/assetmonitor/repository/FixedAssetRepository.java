package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.FixedAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FixedAssetRepository extends JpaRepository<FixedAsset, Long> {
    Optional<FixedAsset> findByAssetTag(String assetTag);
    Optional<FixedAsset> findByRfidEpc(String rfidEpc);
    Optional<FixedAsset> findByBleBeaconMac(String bleBeaconMac);

    @Query("SELECT a FROM FixedAsset a WHERE a.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND a.orgId IS NULL)")
    List<FixedAsset> findAllForTenant(@Param("orgId") String orgId);

    @Query("SELECT a FROM FixedAsset a WHERE a.assetTag = :assetTag AND (a.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND a.orgId IS NULL))")
    Optional<FixedAsset> findByAssetTagForTenant(@Param("assetTag") String assetTag, @Param("orgId") String orgId);

    @Query("SELECT a FROM FixedAsset a WHERE a.rfidEpc = :rfidEpc AND (a.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND a.orgId IS NULL))")
    Optional<FixedAsset> findByRfidEpcForTenant(@Param("rfidEpc") String rfidEpc, @Param("orgId") String orgId);

    @Query("SELECT a FROM FixedAsset a WHERE a.bleBeaconMac = :bleBeaconMac AND (a.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND a.orgId IS NULL))")
    Optional<FixedAsset> findByBleBeaconMacForTenant(@Param("bleBeaconMac") String bleBeaconMac, @Param("orgId") String orgId);
}
