package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.AssetAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AssetAlertRepository extends JpaRepository<AssetAlert, Long> {
    List<AssetAlert> findAllByOrderByTriggeredAtDesc();
    List<AssetAlert> findByStatusOrderByTriggeredAtDesc(String status);
    boolean existsByAssetIdAndAlertTypeAndStatusNot(Long assetId, String alertType, String status);

    @Query("SELECT a FROM AssetAlert a WHERE (a.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND a.orgId IS NULL)) ORDER BY a.triggeredAt DESC")
    List<AssetAlert> findAllForTenantOrderByTriggeredAtDesc(@Param("orgId") String orgId);

    @Query("SELECT a FROM AssetAlert a WHERE a.status = :status AND (a.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND a.orgId IS NULL)) ORDER BY a.triggeredAt DESC")
    List<AssetAlert> findByStatusForTenantOrderByTriggeredAtDesc(@Param("status") String status, @Param("orgId") String orgId);
}
