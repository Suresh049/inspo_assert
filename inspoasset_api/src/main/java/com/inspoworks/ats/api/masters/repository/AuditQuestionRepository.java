package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AuditQuestion;

@Repository
public interface AuditQuestionRepository extends BaseRepository<AuditQuestion, String>{

	List<AuditQuestion> findByCategory(String category);

	@Query("SELECT a FROM AuditQuestion a WHERE " +
		       "LOWER(a.qnId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.category) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.question) LIKE LOWER(CONCAT('%', :search, '%'))  " +
		       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	Page<AuditQuestion> findBySearchData(@Param("search") String search, Pageable pageable);

	@Query("SELECT a FROM AuditQuestion a ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	Page<AuditQuestion> findAllPages(Pageable pageable);

	@Query("SELECT q.qnId FROM AuditQuestion q ORDER BY q.qnId DESC")
    List<String> findAllQnIdsSorted(Pageable pageable);

}
