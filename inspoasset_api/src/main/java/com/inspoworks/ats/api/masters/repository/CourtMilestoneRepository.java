package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.CourtMilestone;

@Repository
public interface CourtMilestoneRepository extends BaseRepository<CourtMilestone, String> {

	List<CourtMilestone> findByCaseId(String caseId);

	@Query(value = "SELECT * FROM tbl_court_milestone cm WHERE cm.case_id = ?1 ORDER BY cm.milestone_date ASC", nativeQuery = true)
	List<CourtMilestone> findByCaseIdOrderByMilestoneDateAsc(String caseId);

}
