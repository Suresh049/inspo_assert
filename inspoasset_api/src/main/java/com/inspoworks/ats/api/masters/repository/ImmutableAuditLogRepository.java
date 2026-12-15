package com.inspoworks.ats.api.masters.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.ImmutableAuditLog;

@Repository
public interface ImmutableAuditLogRepository extends BaseRepository<ImmutableAuditLog, String> {

	ImmutableAuditLog findByAuditLogId(String auditLogId);

	ImmutableAuditLog findByHash(String hash);

	ImmutableAuditLog findFirstByOrderByTimestampDesc();

	@Query("SELECT ial FROM ImmutableAuditLog ial WHERE ial.auditLogId IN "
			+ "(SELECT al.id FROM AuditLog al WHERE al.entityType = :entityType AND al.entityId = :entityId) "
			+ "ORDER BY ial.timestamp ASC")
	List<ImmutableAuditLog> findByEntityTypeAndEntityId(@Param("entityType") String entityType,
			@Param("entityId") String entityId);

	@Query("SELECT ial FROM ImmutableAuditLog ial WHERE ial.timestamp BETWEEN :startDate AND :endDate ORDER BY ial.timestamp DESC")
	List<ImmutableAuditLog> findByTimestampBetween(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

	List<ImmutableAuditLog> findByVerified(Boolean verified);

}
