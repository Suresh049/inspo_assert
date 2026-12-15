package com.inspoworks.ats.api.masters.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.OrganizationFeatureConfig;

@Repository
public interface OrganizationFeatureConfigRepository extends BaseRepository<OrganizationFeatureConfig, String> {

	List<OrganizationFeatureConfig> findByOrgId(String orgId);

	Optional<OrganizationFeatureConfig> findByOrgIdAndFeatureCode(String orgId, String featureCode);

	List<OrganizationFeatureConfig> findByOrgIdAndIsEnabled(String orgId, Boolean isEnabled);

}
