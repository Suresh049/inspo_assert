package com.stanbic.botswana.assetmonitor.tenant;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RetentionPolicyRepository extends JpaRepository<RetentionPolicy, String> {
}
