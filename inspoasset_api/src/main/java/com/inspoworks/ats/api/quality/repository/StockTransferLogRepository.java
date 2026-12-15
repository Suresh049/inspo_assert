package com.inspoworks.ats.api.quality.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.StockTransferLog;

@Repository
public interface StockTransferLogRepository extends JpaRepository<StockTransferLog, Long> {

	@Query("SELECT stl FROM StockTransferLog AS stl WHERE stl.docEntry = :docEntry")
	List<StockTransferLog> findByDocEntry(@Param("docEntry") Integer docEntry);

	@Query("""
			SELECT s FROM StockTransferLog s
			WHERE (:docEntry IS NULL OR s.docEntry = :docEntry)
			  AND (:status IS NULL OR s.status = :status)
			  AND (:search IS NULL
			       OR LOWER(s.transferContext) LIKE LOWER(CONCAT('%',:search,'%'))
			       OR LOWER(s.apiUrl) LIKE LOWER(CONCAT('%',:search,'%')))
			  AND s.createdOn BETWEEN :startDate AND :endDate
			ORDER BY s.createdOn DESC
			""")
	Page<StockTransferLog> findFiltered(@Param("docEntry") Integer docEntry, @Param("status") String status,
			@Param("search") String search, @Param("startDate") Date startDate,
			@Param("endDate") Date endDate, Pageable pageable);
}
