package com.inspoworks.ats.api.masters.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.InspectionSchedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface InspectionScheduleRepository extends BaseRepository<InspectionSchedule, String> {

	@Query("SELECT s FROM InspectionSchedule s WHERE s.active = true")
	List<InspectionSchedule> findByActiveTrue();

	@Query("SELECT DISTINCT s FROM InspectionSchedule s LEFT JOIN FETCH s.assetIds WHERE s.active = true AND s.nextDue <= :date")
	List<InspectionSchedule> findDueSchedules(@Param("date") Date date);

	@Query("SELECT DISTINCT s FROM InspectionSchedule s LEFT JOIN FETCH s.assetIds WHERE s.active = true AND s.nextDue IS NULL")
	List<InspectionSchedule> findNeverRunSchedules();


	@Query(value = """
    SELECT s.* FROM tbl_inspection_schedule s
    WHERE (:search IS NULL
        OR LOWER(s.schedule_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(s.form_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(s.inspector_id::text) LIKE LOWER(CONCAT('%', :search, '%')))
    AND (:active IS NULL OR s.active = :active)
    AND (CAST(:startDate AS timestamp) IS NULL OR s.next_due >= CAST(:startDate AS timestamp))
    AND (CAST(:endDate AS timestamp) IS NULL OR s.next_due <= CAST(:endDate AS timestamp))
    ORDER BY COALESCE(s.modified_on, s.created_on) DESC
    """,
    countQuery = """
    SELECT COUNT(*) FROM tbl_inspection_schedule s
    WHERE (:search IS NULL
        OR LOWER(s.schedule_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(s.form_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(s.inspector_id::text) LIKE LOWER(CONCAT('%', :search, '%')))
    AND (:active IS NULL OR s.active = :active)
    AND (CAST(:startDate AS timestamp) IS NULL OR s.next_due >= CAST(:startDate AS timestamp))
    AND (CAST(:endDate AS timestamp) IS NULL OR s.next_due <= CAST(:endDate AS timestamp))
    """,
    nativeQuery = true)
Page<InspectionSchedule> findByFilters(
    @Param("search") String search,
    @Param("active") Boolean active,
    @Param("startDate") LocalDateTime startDate,
    @Param("endDate") LocalDateTime endDate,
    Pageable pageable
);

	
	@Query("SELECT s.scheduleId FROM InspectionSchedule s ORDER BY s.scheduleId DESC LIMIT 1")
	String findByLastId();

	@Query("SELECT i FROM InspectionSchedule i WHERE i.incidentId = :incidentId")
	Optional<InspectionSchedule> findByIncidentId(@Param("incidentId") String incidentId);

	@Query(value = "SELECT s.* FROM tbl_inspection_schedule s " +
            "JOIN inspection_schedule_assets a ON s.schedule_id = a.schedule_id " +
            "WHERE a.asset_id = :assetId", nativeQuery = true)
List<InspectionSchedule> findByAssetId(@Param("assetId") String assetId);

@Modifying
@Transactional
@Query("DELETE FROM InspectionSchedule s WHERE s.incidentId = :incidentId")
void deleteByIncidentId(@Param("incidentId") String incidentId);

 
    @Query(value = """
        SELECT s.* FROM tbl_inspection_schedule s
        WHERE (:search IS NULL
            OR LOWER(s.schedule_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.form_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.inspector_id::text) LIKE LOWER(CONCAT('%', :search, '%')))
        AND (:active IS NULL OR s.active = :active)
        AND (CAST(:startDate AS timestamp) IS NULL OR s.next_due >= CAST(:startDate AS timestamp))
        AND (CAST(:endDate AS timestamp) IS NULL OR s.next_due <= CAST(:endDate AS timestamp))
        ORDER BY COALESCE(s.modified_on, s.created_on) DESC
        """,
        countQuery = """
        SELECT COUNT(*) FROM tbl_inspection_schedule s
        WHERE (:search IS NULL
            OR LOWER(s.schedule_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.form_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.inspector_id::text) LIKE LOWER(CONCAT('%', :search, '%')))
        AND (:active IS NULL OR s.active = :active)
        AND (CAST(:startDate AS timestamp) IS NULL OR s.next_due >= CAST(:startDate AS timestamp))
        AND (CAST(:endDate AS timestamp) IS NULL OR s.next_due <= CAST(:endDate AS timestamp))
        """,
        nativeQuery = true)
    Page<InspectionSchedule> findByFiltersForAdmin(
        @Param("search") String search,
        @Param("active") Boolean active,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        Pageable pageable);



   @Query(value = """
    SELECT s.* FROM tbl_inspection_schedule s
    WHERE (:search IS NULL
        OR LOWER(s.schedule_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(s.form_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(s.inspector_id::text) LIKE LOWER(CONCAT('%', :search, '%')))
    AND (:active IS NULL OR s.active = :active)
    AND (CAST(:startDate AS timestamp) IS NULL OR s.next_due >= CAST(:startDate AS timestamp))
    AND (CAST(:endDate AS timestamp) IS NULL OR s.next_due <= CAST(:endDate AS timestamp))
    AND (s.created_by = :email OR s.created_by = :userId)
    ORDER BY COALESCE(s.modified_on, s.created_on) DESC
    """,
    countQuery = """
    SELECT COUNT(*) FROM tbl_inspection_schedule s
    WHERE (:search IS NULL
        OR LOWER(s.schedule_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(s.form_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(s.inspector_id::text) LIKE LOWER(CONCAT('%', :search, '%')))
    AND (:active IS NULL OR s.active = :active)
    AND (CAST(:startDate AS timestamp) IS NULL OR s.next_due >= CAST(:startDate AS timestamp))
    AND (CAST(:endDate AS timestamp) IS NULL OR s.next_due <= CAST(:endDate AS timestamp))
    AND (s.created_by = :email OR s.created_by = :userId)
    """,
    nativeQuery = true)
Page<InspectionSchedule> findByFiltersForManager(
    @Param("search") String search,
    @Param("active") Boolean active,
    @Param("startDate") LocalDateTime startDate,
    @Param("endDate") LocalDateTime endDate,
    @Param("email") String email,
    @Param("userId") String userId,
    Pageable pageable);

    @Query(value = """
        SELECT s.* FROM tbl_inspection_schedule s
        WHERE (:search IS NULL
            OR LOWER(s.schedule_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.form_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.inspector_id::text) LIKE LOWER(CONCAT('%', :search, '%')))
        AND (:active IS NULL OR s.active = :active)
        AND (CAST(:startDate AS timestamp) IS NULL OR s.next_due >= CAST(:startDate AS timestamp))
        AND (CAST(:endDate AS timestamp) IS NULL OR s.next_due <= CAST(:endDate AS timestamp))
        AND (s.inspector_id = :userId OR s.inspector_id = :email)
        ORDER BY COALESCE(s.modified_on, s.created_on) DESC
        """,
        countQuery = """
        SELECT COUNT(*) FROM tbl_inspection_schedule s
        WHERE (:search IS NULL
            OR LOWER(s.schedule_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.form_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.inspector_id::text) LIKE LOWER(CONCAT('%', :search, '%')))
        AND (:active IS NULL OR s.active = :active)
        AND (CAST(:startDate AS timestamp) IS NULL OR s.next_due >= CAST(:startDate AS timestamp))
        AND (CAST(:endDate AS timestamp) IS NULL OR s.next_due <= CAST(:endDate AS timestamp))
        AND (s.inspector_id = :userId OR s.inspector_id = :email)
        """,
        nativeQuery = true)
    Page<InspectionSchedule> findByFiltersForUser(
        @Param("search") String search,
        @Param("active") Boolean active,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        @Param("email") String email,
        @Param("userId") String userId,
        Pageable pageable);

    @Query(value = "SELECT s.* FROM tbl_inspection_schedule s " +
            "JOIN inspection_schedule_assets a ON s.schedule_id = a.schedule_id " +
            "WHERE a.asset_id = :assetId AND s.inspector_id = :assignTo", nativeQuery = true)
	List<InspectionSchedule> findByAssetIdAndInspectorId(@Param("assetId")String assetId,@Param("assignTo") String assignTo);
}
