package com.stanbic.botswana.assetmonitor.repository;

import com.stanbic.botswana.assetmonitor.model.AlertRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AlertRuleRepository extends JpaRepository<AlertRule, Long> {
    Optional<AlertRule> findByRuleType(String ruleType);
}
