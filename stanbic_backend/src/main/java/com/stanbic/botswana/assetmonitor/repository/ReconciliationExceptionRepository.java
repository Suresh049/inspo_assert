package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.ReconciliationException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ReconciliationExceptionRepository extends JpaRepository<ReconciliationException, Long> {
    List<ReconciliationException> findAllByOrderByDetectedAtDesc();
    boolean existsByAssetIdAndStatusNot(Long assetId, String status);

    @Query("SELECT r FROM ReconciliationException r WHERE (r.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND r.orgId IS NULL)) ORDER BY r.detectedAt DESC")
    List<ReconciliationException> findAllForTenantOrderByDetectedAtDesc(@Param("orgId") String orgId);
}
