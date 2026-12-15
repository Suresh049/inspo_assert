package com.inspoworks.ats.api.masters.repository;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Organization;


@Repository
public interface OrganizationRepository extends BaseRepository<Organization, String>{

}
