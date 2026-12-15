package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository; 
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Audit;

@Repository
public interface AuditRepository extends BaseRepository<Audit, String>{

	List<Audit> findByAuditId(String auditId);  

	List<Audit> findByAssetId(String assetId);
	
	Audit findByAssetIdAndAuditId(String assetId , String auditId);

	@Query("SELECT a FROM Audit a WHERE " +
		       "LOWER(a.auditId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.assetId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.status) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.attachments) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(a.notes) LIKE LOWER(CONCAT('%', :search, '%')) " +
		       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	Page<Audit> findBySearchData(@Param("search") String search, Pageable pageable);

	@Query("SELECT a FROM Audit a ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	Page<Audit> findAllPages(Pageable pageable); 

}
