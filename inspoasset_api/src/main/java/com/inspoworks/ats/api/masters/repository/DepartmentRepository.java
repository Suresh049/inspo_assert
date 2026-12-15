package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Department;

import java.util.Optional;

@Repository
public interface DepartmentRepository extends BaseRepository<Department, String>{

	
	Department findByDepartmentId(String departmentId);
	
    List<Department> findByDepartmentName(String departmentName);
	
	@Query(value="SELECT aa.* as department FROM tbl_department aa WHERE aa.categoryId=?1 and aa.site_id = ?2 ", nativeQuery = true)
	List<Department> findByDepartmentIdAndSiteId(String categoryId, String siteId);
	
    List<Department> findByDepartmentNameIgnoreCase(String departmentName);

    // @Query("SELECT d FROM Department d WHERE " +
 	//        "LOWER(d.departmentId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	//        "LOWER(d.departmentName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	//        "LOWER(d.siteId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	//        "LOWER(d.impact) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	//        "LOWER(d.description) LIKE LOWER(CONCAT('%', :search, '%')) " + 
 	//        "ORDER BY COALESCE(d.modifiedOn, d.createdOn) DESC")
	// Page<Department> findBySearchData(@Param("search") String search, Pageable pageable);

    // @Query("SELECT d FROM Department d ORDER BY COALESCE(d.modifiedOn,d.createdOn) DESC")
	// Page<Department> findAllPages(Pageable pageable);

@Query(value = "SELECT d FROM Department d WHERE d.status != 'DELETE'",
       countQuery = "SELECT COUNT(d) FROM Department d WHERE d.status != 'DELETE'")
Page<Department> findAllPages(Pageable pageable);

@Query(value = "SELECT d FROM Department d WHERE " +
       "d.status != 'DELETE' AND (" +
       "LOWER(d.departmentId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(d.departmentName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(d.siteId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(d.impact) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(d.description) LIKE LOWER(CONCAT('%', :search, '%')))",
       countQuery = "SELECT COUNT(d) FROM Department d WHERE " +
       "d.status != 'DELETE' AND (" +
       "LOWER(d.departmentId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(d.departmentName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(d.siteId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(d.impact) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(d.description) LIKE LOWER(CONCAT('%', :search, '%')))")
Page<Department> findBySearchData(@Param("search") String search, Pageable pageable);

	@Query("SELECT d FROM Department d WHERE d.departmentId = :departmentId AND d.status = :status")
Optional<Department> findByDepartmentIdAndStatus(@Param("departmentId") String departmentId, @Param("status") String status);

	List<Department> findAllByStatus(String status);


@Query(value = "SELECT COALESCE(MAX(CAST(REGEXP_REPLACE(department_id, '[^0-9]', '', 'g') AS BIGINT)), 0) FROM tbl_department WHERE department_id LIKE 'DEP%'", nativeQuery = true)
Long findMaxSequence();

List<Department> findByStatusIgnoreCase(String status);

}
