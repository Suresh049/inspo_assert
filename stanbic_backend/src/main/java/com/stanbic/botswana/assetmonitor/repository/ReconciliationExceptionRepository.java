package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.ReconciliationException;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReconciliationExceptionRepository extends JpaRepository<ReconciliationException, Long> {
    List<ReconciliationException> findAllByOrderByDetectedAtDesc();
    boolean existsByAssetIdAndStatusNot(Long assetId, String status);
}
