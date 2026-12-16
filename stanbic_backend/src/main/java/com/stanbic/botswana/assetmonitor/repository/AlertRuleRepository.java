package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.AlertRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface AlertRuleRepository extends JpaRepository<AlertRule, Long> {
    Optional<AlertRule> findFirstByRuleType(String ruleType);

    @Query("SELECT r FROM AlertRule r WHERE r.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND r.orgId IS NULL)")
    List<AlertRule> findAllForTenant(@Param("orgId") String orgId);

    @Query("SELECT r FROM AlertRule r WHERE r.ruleType = :ruleType AND (r.orgId = :orgId OR (:orgId = 'ORG-STANBIC-BW' AND r.orgId IS NULL))")
    Optional<AlertRule> findByRuleTypeForTenant(@Param("ruleType") String ruleType, @Param("orgId") String orgId);
}
