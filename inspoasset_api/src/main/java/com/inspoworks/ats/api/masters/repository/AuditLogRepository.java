package com.inspoworks.ats.api.masters.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AuditLog;

@Repository
public interface AuditLogRepository extends BaseRepository<AuditLog, String> {

	List<AuditLog> findByUserId(String userId);

	List<AuditLog> findByEntityType(String entityType);

	List<AuditLog> findByEntityTypeAndEntityId(String entityType, String entityId);

	List<AuditLog> findByAction(String action);

	List<AuditLog> findByResult(String result);

	@Query("SELECT al FROM AuditLog al WHERE al.timestamp BETWEEN :startDate AND :endDate ORDER BY al.timestamp DESC")
	List<AuditLog> findByTimestampBetween(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

	@Query("SELECT al FROM AuditLog al WHERE al.userId = :userId AND al.timestamp BETWEEN :startDate AND :endDate ORDER BY al.timestamp DESC")
	List<AuditLog> findByUserIdAndTimestampBetween(@Param("userId") String userId, @Param("startDate") Date startDate,
			@Param("endDate") Date endDate);

	@Query("SELECT al FROM AuditLog al WHERE al.entityType = :entityType AND al.entityId = :entityId ORDER BY al.timestamp DESC")
	List<AuditLog> findByEntityTypeAndEntityIdOrderByTimestamp(@Param("entityType") String entityType,
			@Param("entityId") String entityId);

	@Query("SELECT al FROM AuditLog al WHERE " 
			+ "(:userId IS NULL OR al.userId = :userId) AND "
			+ "(:action IS NULL OR al.action = :action) AND "
			+ "(:entityType IS NULL OR al.entityType = :entityType) AND "
			+ "(:entityId IS NULL OR al.entityId = :entityId)" + "ORDER BY al.timestamp DESC")
	Page<AuditLog> findWithFilters(
			@Param("userId") String userId, @Param("action") String action, @Param("entityType") String entityType,
			@Param("entityId") String entityId, Pageable pageable);



	List<AuditLog> findBySessionId(String sessionId);

@Query(value = "SELECT al.* FROM audit_logs al " +
    "LEFT JOIN tbl_user u ON al.user_id = u.user_id " +
    "WHERE (:userId IS NULL OR al.user_id = :userId) " +
    "AND (:action IS NULL OR al.action = :action) " +
    "AND (:entityType IS NULL OR al.entity_type = :entityType) " +
    "AND (:entityId IS NULL OR al.entity_id = :entityId) " +
    "AND (CAST(:startDate AS timestamp) IS NULL OR al.timestamp >= CAST(:startDate AS timestamp)) " +
    "AND (CAST(:endDate AS timestamp) IS NULL OR al.timestamp <= CAST(:endDate AS timestamp)) " +
    "AND (:search IS NULL OR :search = '' OR " +
    "  LOWER(CONCAT(u.first_name, ' ', u.last_name)) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
    "  LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
    "  LOWER(al.action) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
    "  LOWER(al.entity_type) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
    "  LOWER(al.entity_name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
    "  LOWER(al.entity_id) LIKE LOWER(CONCAT('%', :search, '%'))) " +
    "ORDER BY al.timestamp DESC",
    countQuery = "SELECT COUNT(*) FROM audit_logs al " +
    "LEFT JOIN tbl_user u ON al.user_id = u.user_id " +
    "WHERE (:userId IS NULL OR al.user_id = :userId) " +
    "AND (:action IS NULL OR al.action = :action) " +
    "AND (:entityType IS NULL OR al.entity_type = :entityType) " +
    "AND (:entityId IS NULL OR al.entity_id = :entityId) " +
    "AND (CAST(:startDate AS timestamp) IS NULL OR al.timestamp >= CAST(:startDate AS timestamp)) " +
    "AND (CAST(:endDate AS timestamp) IS NULL OR al.timestamp <= CAST(:endDate AS timestamp)) " +
    "AND (:search IS NULL OR :search = '' OR " +
    "  LOWER(CONCAT(u.first_name, ' ', u.last_name)) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
    "  LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
    "  LOWER(al.action) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
    "  LOWER(al.entity_type) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
    "  LOWER(al.entity_name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
    "  LOWER(al.entity_id) LIKE LOWER(CONCAT('%', :search, '%')))",
    nativeQuery = true)
Page<AuditLog> findWithFilters(
    @Param("userId") String userId,
    @Param("action") String action,
    @Param("entityType") String entityType,
    @Param("entityId") String entityId,
    @Param("startDate") Date startDate,
    @Param("endDate") Date endDate,
    @Param("search") String search,
    Pageable pageable);

		@Query("SELECT al FROM AuditLog al ORDER BY al.timestamp DESC")
Page<AuditLog> findAllSimple(Pageable pageable);
}
