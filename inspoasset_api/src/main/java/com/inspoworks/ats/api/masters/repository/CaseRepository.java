package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Case;

@Repository
public interface CaseRepository extends BaseRepository<Case, String> {
	List<Case> findByCaseType(String caseType);

	List<Case> findByStatus(String status);

	@Query(value = "SELECT * FROM tbl_case c WHERE c.case_type = ?1 AND c.status = ?2", nativeQuery = true)
	List<Case> findByCaseTypeAndStatus(String caseType, String status);

	Case findByCaseNumber(String caseNumber);

	@Query("SELECT c FROM Case c WHERE " +
	           "c.status <> 'INACTIVE' AND (" +
		       "LOWER(c.caseId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(c.caseNumber) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(c.caseTitle) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(c.caseType) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(c.status) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(c.description) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(c.courtName) LIKE LOWER(CONCAT('%', :search, '%')) OR " + 
		       "LOWER(c.investigatingAgency) LIKE LOWER(CONCAT('%', :search, '%')) OR " + 
		       "LOWER(c.assignedTo) LIKE LOWER(CONCAT('%', :search, '%')) OR " + 
		       "LOWER(c.notes) LIKE LOWER(CONCAT('%', :search, '%')) OR " + 
		       "LOWER(c.courtCaseNumber) LIKE LOWER(CONCAT('%', :search, '%')))  " + 
		       "ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
	Page<Case> findBySearchData(@Param("search") String search, Pageable pageable);

	// @Query("SELECT c FROM Case c ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
	// Page<Case> findAllPages(Pageable pageable);
	@Query("SELECT c FROM Case c WHERE c.status <> 'INACTIVE' " +
       "ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
Page<Case> findAllPages(Pageable pageable);

}
