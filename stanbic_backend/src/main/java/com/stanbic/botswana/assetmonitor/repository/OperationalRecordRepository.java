package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.OperationalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface OperationalRecordRepository extends JpaRepository<OperationalRecord, Long> {
    List<OperationalRecord> findByRecordTypeOrderByRecordDateDesc(String recordType);
    List<OperationalRecord> findAllByOrderByRecordDateDesc();

    @Query("SELECT o FROM OperationalRecord o WHERE o.recordType = :recordType AND (o.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND o.orgId IS NULL)) ORDER BY o.recordDate DESC")
    List<OperationalRecord> findByRecordTypeForTenantOrderByRecordDateDesc(@Param("recordType") String recordType, @Param("orgId") String orgId);

    @Query("SELECT o FROM OperationalRecord o WHERE (o.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND o.orgId IS NULL)) ORDER BY o.recordDate DESC")
    List<OperationalRecord> findAllForTenantOrderByRecordDateDesc(@Param("orgId") String orgId);
}
