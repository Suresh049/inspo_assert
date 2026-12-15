package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.VendorServiceType;

@Repository
public interface VendorServiceTypeRepository extends BaseRepository<VendorServiceType, String>{

	List<VendorServiceType> findByServiceTypeIgnoreCase(String serviceType);

	// @Query("SELECT a FROM VendorServiceType a WHERE " +
	// 	       "LOWER(a.serviceTypeId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	// 	       "LOWER(a.serviceType) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	// 	       "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%'))  " +
	// 	       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	// Page<VendorServiceType> findBySearchData(@Param("search") String search, Pageable pageable);

	// @Query("SELECT a FROM VendorServiceType a ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	// Page<VendorServiceType> findAllPages(Pageable pageable);
	
@Query("SELECT v.serviceTypeId FROM VendorServiceType v ORDER BY v.serviceTypeId DESC")
List<String> findTopServiceTypeId(Pageable pageable);

@Query("SELECT a FROM VendorServiceType a WHERE (a.status IS NULL OR a.status != 'DELETE') " +
       "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "a.createdOn DESC, a.serviceTypeId DESC")
Page<VendorServiceType> findAllPages(Pageable pageable);

@Query("SELECT a FROM VendorServiceType a WHERE " +
       "(a.status IS NULL OR a.status != 'DELETE') AND (" +
       "LOWER(a.serviceTypeId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.serviceType) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')))" +
       " ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "a.createdOn DESC, a.serviceTypeId DESC")
Page<VendorServiceType> findBySearchData(@Param("search") String search, Pageable pageable);
List<VendorServiceType> findAllByServiceTypeIdIn(List<String> ids);

List<VendorServiceType> findByStatusIgnoreCase(String status);


List<VendorServiceType> findByServiceTypeIgnoreCaseAndStatusNot(String trimmedServiceType, String status);
}
