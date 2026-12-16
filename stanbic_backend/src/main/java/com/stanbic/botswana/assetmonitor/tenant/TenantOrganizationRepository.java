package com.stanbic.botswana.assetmonitor.tenant;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TenantOrganizationRepository extends JpaRepository<TenantOrganization, String> {

    Optional<TenantOrganization> findByOrgId(String orgId);

    List<TenantOrganization> findAllByOrderByOrgNameAsc();

    List<TenantOrganization> findByActiveTrueOrderByOrgNameAsc();
}
