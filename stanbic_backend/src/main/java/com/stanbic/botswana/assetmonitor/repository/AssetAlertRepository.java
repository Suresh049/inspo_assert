package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.AssetAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AssetAlertRepository extends JpaRepository<AssetAlert, Long> {
    List<AssetAlert> findAllByOrderByTriggeredAtDesc();
    List<AssetAlert> findByStatusOrderByTriggeredAtDesc(String status);
    boolean existsByAssetIdAndAlertTypeAndStatusNot(Long assetId, String alertType, String status);
}
