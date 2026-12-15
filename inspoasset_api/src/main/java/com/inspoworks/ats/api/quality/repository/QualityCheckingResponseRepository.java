package com.inspoworks.ats.api.quality.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.QualityCheckingResponse;

@Repository
public interface QualityCheckingResponseRepository extends JpaRepository<QualityCheckingResponse, Integer> {

	boolean existsByDocumentNumber(String documentNumber);

	QualityCheckingResponse findTopByOrderByIdDesc();

	Optional<QualityCheckingResponse> findByGrNumber(String grNumber);

	@Query("SELECT q.grNumber FROM QualityCheckingResponse q WHERE q.grNumber IS NOT NULL")
	List<String> findAllGrNumbers();

	@Query("SELECT COUNT(q) FROM QualityCheckingResponse q")
	Integer totalCount();

	@Query("SELECT COUNT(q) FROM QualityCheckingResponse q WHERE q.documentType = :docType")
	Integer statusCount(@Param("docType") String docType);

	@Query("SELECT q.documentNumber FROM QualityCheckingResponse q WHERE q.documentType = :docType")
	List<String> findAllGrns(@Param("docType") String docType);

	@Query(value = """
			SELECT id, created_by, created_on, modified_by, modified_on, version_no,
			       document_date, document_number, document_type, posting_date, gr_number, inspection_id,
			       gate_pass_no,total_accepted_qty,total_rejected_qty,total_quarantine_qty
			FROM tbl_quality_checking_response
			WHERE (LOWER(document_number) LIKE :search
			    OR LOWER(document_type)   LIKE :search)
			AND (:documentType = '%' OR document_type = :documentType)
			AND created_on BETWEEN :startDate AND :endDate
			ORDER BY id DESC
			""", countQuery = """
			SELECT COUNT(*) FROM tbl_quality_checking_response
			WHERE (LOWER(document_number) LIKE :search
			    OR LOWER(document_type)   LIKE :search)
			AND (:documentType = '%' OR document_type = :documentType)
			AND created_on BETWEEN :startDate AND :endDate
			""", nativeQuery = true)
	Page<QualityCheckingResponse> findByFilters(@Param("search") String search,
			@Param("documentType") String documentType, @Param("startDate") LocalDateTime startDate,
			@Param("endDate") LocalDateTime endDate, Pageable pageable);

	@Query(value = """
			SELECT
			    SUM(CAST(total_accepted_qty   AS NUMERIC)) AS totalAcceptedQty,
			    SUM(CAST(total_rejected_qty   AS NUMERIC)) AS totalRejectedQty,
			    SUM(CAST(total_quarantine_qty AS NUMERIC)) AS totalQuarantineQty
			FROM tbl_quality_checking_response
			""", nativeQuery = true)
	Map<String, Object> getQCTotals();

	@Query(value = """
			SELECT id, created_by, created_on, modified_by, modified_on, version_no,
			       document_date, document_number, document_type, posting_date, gr_number, inspection_id,
			       gate_pass_no,total_accepted_qty,total_rejected_qty,total_quarantine_qty
			FROM tbl_quality_checking_response
			WHERE (LOWER(document_number) LIKE :search
			    OR LOWER(document_type)   LIKE :search)
			AND (:documentType = '%' OR document_type = :documentType)
			AND created_on BETWEEN :startDate AND :endDate
			ORDER BY id DESC
			""", nativeQuery = true)
	List<QualityCheckingResponse> findByExportFilters(@Param("search") String search,
			@Param("documentType") String documentType, @Param("startDate") LocalDateTime startDate,
			@Param("endDate") LocalDateTime endDate);
}
