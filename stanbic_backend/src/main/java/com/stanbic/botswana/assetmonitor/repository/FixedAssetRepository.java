package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.FixedAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface FixedAssetRepository extends JpaRepository<FixedAsset, Long> {
    Optional<FixedAsset> findByAssetTag(String assetTag);
    Optional<FixedAsset> findByRfidEpc(String rfidEpc);
    Optional<FixedAsset> findByBleBeaconMac(String bleBeaconMac);
}
