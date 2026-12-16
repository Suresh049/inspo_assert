package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.MovementApproval;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovementApprovalRepository extends JpaRepository<MovementApproval, Long> {
    List<MovementApproval> findByAssetIdAndActiveTrue(Long assetId);
}
