package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.IncidentQuery;

@Repository
public interface IncidentQueryRepository extends BaseRepository<IncidentQuery, String>{

	List<IncidentQuery> findByIncidentId(String incidentId);
 
}
