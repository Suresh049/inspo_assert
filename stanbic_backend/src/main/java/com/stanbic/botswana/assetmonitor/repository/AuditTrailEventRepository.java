package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.AuditTrailEvent;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AuditTrailEventRepository extends JpaRepository<AuditTrailEvent, Long> {
    List<AuditTrailEvent> findTop200ByOrderByOccurredAtDesc();
    List<AuditTrailEvent> findByAssetTagOrderByOccurredAtDesc(String assetTag);

    @Query("SELECT e FROM AuditTrailEvent e WHERE (e.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND e.orgId IS NULL)) ORDER BY e.occurredAt DESC")
    List<AuditTrailEvent> findForTenantOrderByOccurredAtDesc(@Param("orgId") String orgId, Pageable pageable);

    default List<AuditTrailEvent> findTop200ForTenantOrderByOccurredAtDesc(String orgId) {
        return findForTenantOrderByOccurredAtDesc(orgId, PageRequest.of(0, 200));
    }

    @Query("SELECT e FROM AuditTrailEvent e WHERE e.assetTag = :assetTag AND (e.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND e.orgId IS NULL)) ORDER BY e.occurredAt DESC")
    List<AuditTrailEvent> findByAssetTagForTenantOrderByOccurredAtDesc(@Param("assetTag") String assetTag, @Param("orgId") String orgId);
}
