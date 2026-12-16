package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.OperationalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OperationalRecordRepository extends JpaRepository<OperationalRecord, Long> {
    List<OperationalRecord> findByRecordTypeOrderByRecordDateDesc(String recordType);
    List<OperationalRecord> findAllByOrderByRecordDateDesc();
}
