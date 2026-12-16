package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.AuditTrailEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditTrailEventRepository extends JpaRepository<AuditTrailEvent, Long> {
    List<AuditTrailEvent> findTop200ByOrderByOccurredAtDesc();
    List<AuditTrailEvent> findByAssetTagOrderByOccurredAtDesc(String assetTag);
}
