package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.ConflictOfInterest;

@Repository
public interface ConflictOfInterestRepository extends BaseRepository<ConflictOfInterest, String> {

	List<ConflictOfInterest> findByUserId(String userId);

	List<ConflictOfInterest> findByStatus(String status);

	List<ConflictOfInterest> findByUserIdAndStatus(String userId, String status);

	@Query("SELECT coi FROM ConflictOfInterest coi WHERE coi.userId = :userId AND coi.entityType = :entityType AND coi.entityId = :entityId AND coi.status IN ('PENDING', 'APPROVED')")
	List<ConflictOfInterest> findActiveConflicts(@Param("userId") String userId, @Param("entityType") String entityType,
			@Param("entityId") String entityId);

	@Query("SELECT coi FROM ConflictOfInterest coi WHERE coi.status = 'PENDING'  ORDER BY coi.declaredDate ASC")
	List<ConflictOfInterest> findPendingReviews();

	List<ConflictOfInterest> findByEntityTypeAndEntityId(String entityType, String entityId);


	@Query("SELECT coi FROM ConflictOfInterest coi WHERE " + "(:userId IS NULL OR coi.userId = :userId) AND "
			+ "(:status IS NULL OR coi.status = :status) AND "
			+ "(:entityType IS NULL OR coi.entityType = :entityType) ORDER BY coi.declaredDate DESC")
	List<ConflictOfInterest> findWithFilters(@Param("userId") String userId, @Param("status") String status,
			@Param("entityType") String entityType);

			@Query("SELECT c FROM ConflictOfInterest c WHERE c.userId = :userId " +
       "ORDER BY CASE WHEN c.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "c.createdOn DESC, c.id DESC")
List<ConflictOfInterest> findByUserIdSorted(@Param("userId") String userId);

}
