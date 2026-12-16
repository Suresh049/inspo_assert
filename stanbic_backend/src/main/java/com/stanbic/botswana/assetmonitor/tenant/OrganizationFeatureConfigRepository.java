package com.stanbic.botswana.assetmonitor.tenant;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrganizationFeatureConfigRepository extends JpaRepository<OrganizationFeatureConfig, Long> {

    List<OrganizationFeatureConfig> findByOrgIdOrderByFeatureCodeAsc(String orgId);

    Optional<OrganizationFeatureConfig> findByOrgIdAndFeatureCode(String orgId, String featureCode);
}
