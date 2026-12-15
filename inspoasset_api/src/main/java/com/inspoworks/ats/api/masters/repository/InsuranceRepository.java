package com.inspoworks.ats.api.masters.repository;

 import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Insurance;
import java.time.LocalDateTime;

@Repository
public interface InsuranceRepository extends BaseRepository<Insurance, String>{
 
    
    @Query(value = "SELECT * FROM tbl_insurance i WHERE EXTRACT(DAY FROM (i.end_date - CURRENT_DATE)) = ?1 AND i.status = 'Active'", nativeQuery = true)
    List<Insurance> findExpiringInsurance(int days);

    @Query("SELECT i FROM Insurance i WHERE " +
 	       "LOWER(i.insuranceId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	       "LOWER(i.insuranceCompany) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	       "LOWER(i.policyNo) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	       "LOWER(i.premium) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	       "LOWER(i.status) LIKE LOWER(CONCAT('%', :search, '%')) " + 
 	       "ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC")
	Page<Insurance> findBySearchData(String search, Pageable pageable);

    @Query("SELECT i FROM Insurance i ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC")
	Page<Insurance> findAllPages(Pageable pageable);
	
	@Query("SELECT i.insuranceId FROM Insurance i ORDER BY i.insuranceId DESC")
    List<String> findAllInsuranceIdsSorted();

    boolean existsByPolicyNo(String policyNo);

    boolean existsByPolicyNoAndInsuranceIdNot(String policyNo, String insuranceId);
	 Insurance findByPolicyNo(String policyNo);
	
	List<Insurance> findByStatusIgnoreCase(String status);
	
@Query(value = """
    SELECT * FROM tbl_insurance i
    WHERE (:search IS NULL 
        OR LOWER(i.insurance_company) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.policy_no) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.insurance_type) LIKE LOWER(CONCAT('%', :search, '%')))
        AND i.status <> 'INACTIVE'
        AND (:status IS NULL OR i.status = :status)
    AND (CAST(:startDate AS timestamp) IS NULL OR i.start_date >= CAST(:startDate AS timestamp))
    AND (CAST(:endDate AS timestamp) IS NULL OR i.end_date <= CAST(:endDate AS timestamp))
    ORDER BY COALESCE(i.modified_on, i.created_on) DESC
    """,
    countQuery = """
    SELECT COUNT(*) FROM tbl_insurance i
    WHERE (:search IS NULL 
        OR LOWER(i.insurance_company) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.policy_no) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.insurance_type) LIKE LOWER(CONCAT('%', :search, '%')))
         AND i.status <> 'INACTIVE'
        AND (:status IS NULL OR i.status = :status)
    AND (CAST(:startDate AS timestamp) IS NULL OR i.start_date >= CAST(:startDate AS timestamp))
    AND (CAST(:endDate AS timestamp) IS NULL OR i.end_date <= CAST(:endDate AS timestamp))
    """,
    nativeQuery = true)
Page<Insurance> findByFilters(
    @Param("search") String search,
    @Param("status") String status,
    @Param("startDate") LocalDateTime startDate,
    @Param("endDate") LocalDateTime endDate,
    Pageable pageable
);

List<Insurance> findByStatus(String status);
List<Insurance> findByExpiryNotifiedFalse();
List<Insurance> findByEndDateIsNotNull();
}
