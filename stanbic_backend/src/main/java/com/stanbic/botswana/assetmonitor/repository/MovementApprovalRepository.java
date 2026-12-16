package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.MovementApproval;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MovementApprovalRepository extends JpaRepository<MovementApproval, Long> {
    List<MovementApproval> findByAssetIdAndActiveTrue(Long assetId);

    @Query("SELECT m FROM MovementApproval m WHERE m.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND m.orgId IS NULL)")
    List<MovementApproval> findAllForTenant(@Param("orgId") String orgId);
}
