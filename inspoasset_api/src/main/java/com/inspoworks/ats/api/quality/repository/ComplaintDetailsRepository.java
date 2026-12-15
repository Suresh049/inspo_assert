package com.inspoworks.ats.api.quality.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.ComplaintDetails;

@Repository
public interface ComplaintDetailsRepository extends JpaRepository<ComplaintDetails, Long> {

	boolean existsByCode(String code);

	boolean existsByCodeAndIdNot(String code, Long id);

	Optional<ComplaintDetails> findByCode(String code);

	/**
	 * Paginated query with optional filters: - free-text search on code,
	 * customerName, serviceEngineerName - date range on complaintDate - status
	 * filter
	 * @param customerId 
	 */

	@Query(value = """
			SELECT * FROM tbl_complaint_details cd
			WHERE (:search IS NULL OR :search = ''
			       OR LOWER(cd.customer_name) LIKE LOWER(CONCAT('%',:search,'%'))
			       OR LOWER(cd.service_engineer_name) LIKE LOWER(CONCAT('%',:search,'%'))
			       OR LOWER(cd.complaint_type) LIKE LOWER(CONCAT('%',:search,'%'))
			       OR LOWER(cd.complaint_mode) LIKE LOWER(CONCAT('%',:search,'%')))
			AND (:startDate IS NULL OR cd.complaint_date >= CAST(:startDate AS DATE))
			AND (:endDate IS NULL OR cd.complaint_date <= CAST(:endDate AS DATE))
			AND (:status IS NULL OR :status = '' OR CAST(cd.complaint_status AS TEXT) = :status)
			AND (:customerId IS NULL OR :customerId = '' OR CAST(cd.customer_id AS TEXT) = :customerId)
			ORDER BY cd.created_at DESC
			""", countQuery = """
			SELECT COUNT(*) FROM tbl_complaint_details cd
			WHERE (:search IS NULL OR :search = ''
			       OR LOWER(cd.customer_name) LIKE LOWER(CONCAT('%',:search,'%'))
			       OR LOWER(cd.service_engineer_name) LIKE LOWER(CONCAT('%',:search,'%'))
			       OR LOWER(cd.complaint_type) LIKE LOWER(CONCAT('%',:search,'%'))
			       OR LOWER(cd.complaint_mode) LIKE LOWER(CONCAT('%',:search,'%')))
			AND (:startDate IS NULL OR cd.complaint_date >= CAST(:startDate AS DATE))
			AND (:endDate IS NULL OR cd.complaint_date <= CAST(:endDate AS DATE))
			AND (:status IS NULL OR :status = '' OR CAST(cd.complaint_status AS TEXT) = :status)
			AND (:customerId IS NULL OR :customerId = '' OR CAST(cd.customer_id AS TEXT) = :customerId)
			""", nativeQuery = true)
	Page<ComplaintDetails> findFiltered(@Param("search") String search, @Param("startDate") String startDate,
			@Param("endDate") String endDate, @Param("status") String status, @Param("customerId") String customerId, Pageable pageable);
	
	// Count queries for KPI cards
	long countByComplaintStatus(ComplaintDetails.ComplaintStatus status);

	@Query("SELECT COUNT(c) FROM ComplaintDetails c WHERE c.complaintDate BETWEEN :start AND :end")
	long countByDateRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

	ComplaintDetails findTopByOrderByIdDesc();

	@Query("""
			SELECT DISTINCT c FROM ComplaintDetails c
			  LEFT JOIN FETCH c.productList
			WHERE
			  (:search    = '' OR LOWER(c.complaintNo) LIKE LOWER(CONCAT('%',:search,'%'))
			                  OR LOWER(c.customerName) LIKE LOWER(CONCAT('%',:search,'%'))
			                  OR LOWER(c.code)          LIKE LOWER(CONCAT('%',:search,'%')))
			  AND (:status    = '' OR CAST(c.complaintStatus AS string) = :status)
			  AND (:startDate = '' OR CAST(c.complaintDate   AS string) >= :startDate)
			  AND (:endDate   = '' OR CAST(c.complaintDate   AS string) <= :endDate)
			  AND (:customerId = '' OR CAST(c.customerId AS string) = :customerId)
			ORDER BY c.complaintDate DESC, c.id DESC
			""")
	List<ComplaintDetails> findAllForExportBase(@Param("search") String search, @Param("status") String status,
			@Param("startDate") String startDate, @Param("endDate") String endDate, @Param("customerId") String customerId);
	// ── Step 2a: hydrate followups for a given ID set ─────────────────────────
	@Query("""
			SELECT DISTINCT c FROM ComplaintDetails c
			  LEFT JOIN FETCH c.followups
			WHERE c.id IN :ids
			""")
	List<ComplaintDetails> findAllWithFollowupsByIds(@Param("ids") List<Long> ids);

	// ── Step 2b: hydrate attachments for a given ID set ───────────────────────
	@Query("""
			SELECT DISTINCT c FROM ComplaintDetails c
			  LEFT JOIN FETCH c.attachments
			WHERE c.id IN :ids
			""")
	List<ComplaintDetails> findAllWithAttachmentsByIds(@Param("ids") List<Long> ids);

	// ── Single-record variants (same split approach) ───────────────────────────
	@Query("""
			SELECT DISTINCT c FROM ComplaintDetails c
			  LEFT JOIN FETCH c.productList
			WHERE c.complaintNo = :complaintNo
			""")
	Optional<ComplaintDetails> findByComplaintNoWithProducts(@Param("complaintNo") String complaintNo);

	@Query("""
			SELECT DISTINCT c FROM ComplaintDetails c
			  LEFT JOIN FETCH c.followups
			WHERE c.complaintNo = :complaintNo
			""")
	Optional<ComplaintDetails> findByComplaintNoWithFollowups(@Param("complaintNo") String complaintNo);

	@Query("""
			SELECT DISTINCT c FROM ComplaintDetails c
			  LEFT JOIN FETCH c.attachments
			WHERE c.complaintNo = :complaintNo
			""")
	Optional<ComplaintDetails> findByComplaintNoWithAttachments(@Param("complaintNo") String complaintNo);

	@Query("""
			SELECT DISTINCT c FROM ComplaintDetails c
			  LEFT JOIN FETCH c.productList
			WHERE (:status    = '' OR CAST(c.complaintStatus AS string) = :status)
			  AND (:startDate = '' OR CAST(c.complaintDate   AS string) >= :startDate)
			  AND (:endDate   = '' OR CAST(c.complaintDate   AS string) <= :endDate)
			ORDER BY c.complaintDate DESC, c.id DESC
			""")
	List<ComplaintDetails> findAllForExportBaseReport(@Param("status") String status,
			@Param("startDate") String startDate, @Param("endDate") String endDate);

	@Query("SELECT COUNT(DISTINCT c.customerId) FROM ComplaintDetails c")
	long countByComplaintCustomers();

	@Query("SELECT DISTINCT c.customerId FROM ComplaintDetails c")
	List<String> getCustomerList();

	@Query("SELECT c FROM ComplaintDetails c WHERE c.documentNumber = :docNum")
	List<ComplaintDetails> findByDocumentNumber(@Param("docNum") String docNum);
}