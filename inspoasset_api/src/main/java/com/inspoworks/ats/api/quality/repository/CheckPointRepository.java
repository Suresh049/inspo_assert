package com.inspoworks.ats.api.quality.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.CheckPoint;

@Repository
public interface CheckPointRepository extends JpaRepository<CheckPoint, Integer> {

	Optional<CheckPoint> findByName(String name);

	@Query("SELECT COUNT(*) FROM CheckPoint AS cp WHERE cp.status != 'INACTIVE'")
	Integer findAllActiveCount();
	
	@Query("SELECT COUNT(*) FROM CheckPoint AS cp WHERE cp.status = 'INACTIVE'")
	Integer findAllInActiveCount();
	
	@Query("SELECT COUNT(*) FROM CheckPoint AS cp ")
	Integer findAllCount();

	@Query(value = """
    SELECT * FROM tbl_check_point c
    WHERE (CAST(:search AS text) IS NULL
        OR LOWER(c.name)            LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
        OR LOWER(c.code)            LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
        OR LOWER(c.unit)            LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
        OR LOWER(c.inspection_type) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%')))
    AND (CAST(:status AS text) IS NULL OR c.status = CAST(:status AS text))
    AND (CAST(:startDate AS timestamp) IS NULL OR c.created_on >= CAST(:startDate AS timestamp))
    AND (CAST(:endDate   AS timestamp) IS NULL OR c.created_on <= CAST(:endDate   AS timestamp))
    ORDER BY COALESCE(c.modified_on, c.created_on) DESC
    """,
    countQuery = """
    SELECT COUNT(*) FROM tbl_check_point c
    WHERE (CAST(:search AS text) IS NULL
        OR LOWER(c.name)            LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
        OR LOWER(c.code)            LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
        OR LOWER(c.unit)            LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
        OR LOWER(c.inspection_type) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%')))
    AND (CAST(:status AS text) IS NULL OR c.status = CAST(:status AS text))
    AND (CAST(:startDate AS timestamp) IS NULL OR c.created_on >= CAST(:startDate AS timestamp))
    AND (CAST(:endDate   AS timestamp) IS NULL OR c.created_on <= CAST(:endDate   AS timestamp))
    """,
    nativeQuery = true)
Page<CheckPoint> findByFilters(
    @Param("search")    String search,
    @Param("status")    String status,
    @Param("startDate") LocalDateTime startDate,
    @Param("endDate")   LocalDateTime endDate,
    Pageable pageable);

	@Query(value = """
		    SELECT * FROM tbl_check_point c
		    WHERE (CAST(:search AS text) IS NULL
		        OR LOWER(c.name)            LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
		        OR LOWER(c.code)            LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
		        OR LOWER(c.unit)            LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
		        OR LOWER(c.inspection_type) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
		        OR LOWER(c.remarks) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%')))
		    AND (CAST(:status AS text) IS NULL OR c.status = CAST(:status AS text))
		    ORDER BY COALESCE(c.created_on) DESC
		    """,
		    nativeQuery = true)
		Page<CheckPoint> findByFilters1(
		    @Param("search")    String search,
		    @Param("status")    String status,
		    Pageable pageable);

	@Query("SELECT cp FROM CheckPoint AS cp WHERE cp.status != 'INACTIVE'")
	List<CheckPoint> findAllActive();

	Optional<CheckPoint> findByCode(String code);
}
