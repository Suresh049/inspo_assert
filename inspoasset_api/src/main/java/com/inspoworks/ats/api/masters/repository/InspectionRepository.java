package com.inspoworks.ats.api.masters.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.model.StatusCount;
import com.inspoworks.ats.api.service.InspectionReportRow;

import java.time.LocalDateTime;

@Repository
public interface InspectionRepository extends BaseRepository<Inspection, String> ,JpaSpecificationExecutor<Inspection>{



	@Query("SELECT i FROM Inspection i WHERE  i.scheduledDate <= :today "
			+ "AND i.status NOT IN ('COMPLETED', 'CANCELLED')")
	List<Inspection> findDue(@Param("today") Date today);


	@Query("SELECT i FROM Inspection i ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC")
	Page<Inspection> findAllPages(Pageable pageable);

	@Query("SELECT i FROM Inspection i WHERE   i.inspectorId = :inspectorId "
			+ "AND i.assetId = :assetId " + "AND i.siteId = :siteId " + "AND i.scheduledDate = :scheduledDate ")
	Optional<Inspection> findByInspectorWiseTask(@Param("inspectorId") String inspectorId, @Param("siteId") String siteId, @Param("assetId") String assetId,
			@Param("scheduledDate") Date date);
	
	@Query("SELECT i FROM Inspection i WHERE   i.inspectorId = :inspectorId "
			+ "AND i.assetId = :assetId "  + "AND i.scheduledDate = :scheduledDate ")
	Optional<Inspection> findByInspectorWiseTask1(@Param("inspectorId") String inspectorId,
		 @Param("assetId") String assetId,
			@Param("scheduledDate") Date date);

	@Query("SELECT i FROM Inspection i WHERE  i.status NOT IN ( 'COMPLETED','OVERDUE','CANCELED' )")
	List<Inspection> findAllpendingstatus();

	// @Query("SELECT i FROM Inspection i WHERE i.status = 'COMPLETED'  "
	// 		+ "AND i.completedDate >= :startDate " + "AND i.completedDate < :endDate "
	// 		+ "ORDER BY i.completedDate DESC")
	// List<Inspection> findCompletedByDateRange(
	// 		@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

   
@Query("SELECT i FROM Inspection i WHERE i.status = 'COMPLETED' " +
       "AND (i.completedDate IS NULL OR (i.completedDate >= :startDate AND i.completedDate < :endDate)) " +
       "ORDER BY COALESCE(i.completedDate, i.createdOn) DESC")
List<Inspection> findCompletedByDateRange(
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate);

	@Query("SELECT i.inspectionId FROM Inspection i ORDER BY i.inspectionId DESC LIMIT 1")
	String findTopInspectionId();

	Inspection findTopByOrderByInspectionIdDesc();
	
	@Query("SELECT i.inspectionId FROM Inspection i ORDER BY i.inspectionId DESC LIMIT 1")
	String findLastInspectionId();

	@Query("SELECT i FROM Inspection i WHERE i.incidentId = :incidentId ORDER BY i.inspectionId DESC")
	List<Inspection> findByIncidentId(@Param("incidentId") String incidentId);

	@Query("SELECT i FROM Inspection i WHERE i.incidentId = :incidentId ORDER BY i.createdOn DESC")
	Page<Inspection> findByIncidentPage(@Param("incidentId")String incidentId, Pageable pageable);


@Query(value = "SELECT * FROM tbl_inspection i WHERE " +
       "(CAST(:status AS VARCHAR) IS NULL OR i.status = CAST(:status AS VARCHAR)) AND " +
       "(CAST(:inspectorId AS VARCHAR) IS NULL OR i.inspector_id = CAST(:inspectorId AS VARCHAR)) AND " +
       "(CAST(:assetId AS VARCHAR) IS NULL OR i.asset_id = CAST(:assetId AS VARCHAR)) AND " +
       "(CAST(:siteId AS VARCHAR) IS NULL OR i.site_id = CAST(:siteId AS VARCHAR)) AND " +
       "(CAST(:auditId AS VARCHAR) IS NULL OR i.audit_id = CAST(:auditId AS VARCHAR)) AND " +
       "(CAST(:from AS DATE) IS NULL OR i.scheduled_date >= CAST(:from AS DATE)) AND " +
       "(CAST(:to AS DATE) IS NULL OR i.scheduled_date <= CAST(:to AS DATE)) AND " +
       "(i.created_by = CAST(:currentUserId AS VARCHAR) OR i.inspector_id = CAST(:currentUserId AS VARCHAR))",
       nativeQuery = true)
List<Inspection> findWithFiltersAndUser(
        @Param("status") String status,
        @Param("inspectorId") String inspectorId,
        @Param("assetId") String assetId,
        @Param("siteId") String siteId,
        @Param("auditId") String auditId,
        @Param("from") String from,     
        @Param("to") String to,        
        @Param("currentUserId") String currentUserId);


@Query(value = "SELECT * FROM tbl_inspection i WHERE " +
       "(CAST(:status AS VARCHAR) IS NULL OR i.status = CAST(:status AS VARCHAR)) AND " +
       "(CAST(:inspectorId AS VARCHAR) IS NULL OR i.inspector_id = CAST(:inspectorId AS VARCHAR)) AND " +
       "(CAST(:assetId AS VARCHAR) IS NULL OR i.asset_id = CAST(:assetId AS VARCHAR)) AND " +
       "(CAST(:siteId AS VARCHAR) IS NULL OR i.site_id = CAST(:siteId AS VARCHAR)) AND " +
       "(CAST(:auditId AS VARCHAR) IS NULL OR i.audit_id = CAST(:auditId AS VARCHAR)) AND " +
       "(CAST(:from AS DATE) IS NULL OR i.scheduled_date >= CAST(:from AS DATE)) AND " +
       "(CAST(:to AS DATE) IS NULL OR i.scheduled_date <= CAST(:to AS DATE))",
       nativeQuery = true)
List<Inspection> findWithFiltersOnly(
        @Param("status") String status,
        @Param("inspectorId") String inspectorId,
        @Param("assetId") String assetId,
        @Param("siteId") String siteId,
        @Param("auditId") String auditId,
        @Param("from") String from,     
        @Param("to") String to);         



@Query("""
    SELECT i FROM Inspection i
    LEFT JOIN Asset a ON i.assetId = a.assetId
    LEFT JOIN User u ON i.inspectorId = u.userId
    WHERE (
        :search IS NULL OR :search = ''
        OR LOWER(i.inspectionId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(a.assetName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.siteId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.status) LIKE LOWER(CONCAT('%', :search, '%'))
    )
    AND (:status IS NULL OR :status = '' OR i.status = :status)
    AND (:formId IS NULL OR :formId = '' OR :formId MEMBER OF i.formIds)
    AND i.scheduledDate BETWEEN :startDate AND :endDate
    ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC
""")
Page<Inspection> findAllForAdmin(
    @Param("search") String search,
    @Param("status") String status,
    @Param("formId") String formId,
    @Param("startDate") Date startDate,
    @Param("endDate") Date endDate,
    Pageable pageable);

@Query("""
    SELECT i FROM Inspection i
    LEFT JOIN Asset a ON i.assetId = a.assetId
    LEFT JOIN User u ON i.inspectorId = u.userId
    WHERE (
        :search IS NULL OR :search = ''
        OR LOWER(i.inspectionId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
		OR LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(a.assetName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.siteId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.status) LIKE LOWER(CONCAT('%', :search, '%'))
    )
    AND (:formId IS NULL OR :formId = '' OR :formId MEMBER OF i.formIds)
    AND i.scheduledDate BETWEEN :startDate AND :endDate
    AND i.status NOT IN ('COMPLETED', 'CANCELLED','OVERDUE')
    AND i.scheduledDate > :today
    ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC
""")
Page<Inspection> findAllDueForAdmin(
    @Param("search") String search,
    @Param("formId") String formId,
    @Param("startDate") Date startDate,
    @Param("endDate") Date endDate,
    @Param("today") Date today,
    Pageable pageable);

@Query("""
    SELECT i FROM Inspection i
    LEFT JOIN Incident inc ON inc.incidentId = i.incidentId
    LEFT JOIN Asset a ON i.assetId = a.assetId
    LEFT JOIN User u ON i.inspectorId = u.userId
    WHERE (
        :search IS NULL OR :search = ''
        OR LOWER(i.inspectionId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
		OR LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(a.assetName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.siteId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.status) LIKE LOWER(CONCAT('%', :search, '%'))
    )
    AND (:status IS NULL OR :status = '' OR i.status = :status)
    AND (:formId IS NULL OR :formId = '' OR :formId MEMBER OF i.formIds)
    AND i.scheduledDate BETWEEN :startDate AND :endDate
    AND ( i.inspectorId = :userId OR i.inspectorId = :email )
    ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC
""")
Page<Inspection> findAllForUser(
    @Param("search") String search,
    @Param("status") String status,
    @Param("formId") String formId,
    @Param("startDate") Date startDate,
    @Param("endDate") Date endDate,
    @Param("email") String email,
    @Param("userId") String userId,
    Pageable pageable);

@Query("""
    SELECT i FROM Inspection i
    LEFT JOIN Incident inc ON inc.incidentId = i.incidentId
    LEFT JOIN Asset a ON i.assetId = a.assetId
    LEFT JOIN User u ON i.inspectorId = u.userId
    WHERE (
        :search IS NULL OR :search = ''
        OR LOWER(i.inspectionId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
		OR LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(a.assetName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.siteId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.status) LIKE LOWER(CONCAT('%', :search, '%'))
    )
    AND (:formId IS NULL OR :formId = '' OR :formId MEMBER OF i.formIds)
    AND i.scheduledDate BETWEEN :startDate AND :endDate
    AND i.status NOT IN ('COMPLETED', 'CANCELLED','OVERDUE')
    AND i.scheduledDate > :today
    AND ( i.inspectorId = :userId OR i.inspectorId = :email )
    ORDER BY i.scheduledDate ASC
""")
//inc.createdBy = :email OR inc.createdBy = :userId
Page<Inspection> findAllDueForUser(
    @Param("search") String search,
    @Param("formId") String formId,
    @Param("startDate") Date startDate,
    @Param("endDate") Date endDate,
    @Param("today") Date today,
    @Param("email") String email,
    @Param("userId") String userId,
    Pageable pageable);


@Query("""
    SELECT i FROM Inspection i
    JOIN Incident inc ON inc.incidentId = i.incidentId
    LEFT JOIN Asset a ON i.assetId = a.assetId
    LEFT JOIN User u ON i.inspectorId = u.userId
    WHERE (
        :search IS NULL OR :search = ''
        OR LOWER(i.inspectionId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
		OR LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(a.assetName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.siteId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.status) LIKE LOWER(CONCAT('%', :search, '%'))
    )
    AND (:status IS NULL OR :status = '' OR i.status = :status)
    AND (:formId IS NULL OR :formId = '' OR :formId MEMBER OF i.formIds)
    AND i.scheduledDate BETWEEN :startDate AND :endDate
    AND ( i.createdBy = :email OR i.createdBy = :userId )
    ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC
""")
Page<Inspection> findAllForManager1(
    @Param("search") String search,
    @Param("status") String status,
    @Param("formId") String formId,
    @Param("startDate") Date startDate,
    @Param("endDate") Date endDate,
    @Param("email") String email,
    @Param("userId") String userId,
    Pageable pageable);

@Query("""
    SELECT i FROM Inspection i
    JOIN Incident inc ON inc.incidentId = i.incidentId
    LEFT JOIN Asset a ON i.assetId = a.assetId
    LEFT JOIN User u ON i.inspectorId = u.userId
    WHERE (
        :search IS NULL OR :search = ''
        OR LOWER(i.inspectionId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
		OR LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(a.assetName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.siteId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.status) LIKE LOWER(CONCAT('%', :search, '%'))
    )
    AND (:formId IS NULL OR :formId = '' OR :formId MEMBER OF i.formIds)
    AND i.scheduledDate BETWEEN :startDate AND :endDate
    AND i.status NOT IN ('COMPLETED', 'CANCELLED')
    AND i.scheduledDate <= :today
    AND ( i.createdBy = :email OR i.createdBy = :userId )
    ORDER BY i.scheduledDate ASC
""")
Page<Inspection> findAllDueForManager1(
    @Param("search") String search,
    @Param("formId") String formId,
    @Param("startDate") Date startDate,
    @Param("endDate") Date endDate,
    @Param("today") Date today,
    @Param("email") String email,
    @Param("userId") String userId,
    Pageable pageable);



@Query("""
    SELECT i FROM Inspection i
    JOIN Incident inc ON inc.incidentId = i.incidentId
    LEFT JOIN Asset a ON i.assetId = a.assetId
    LEFT JOIN User u ON i.inspectorId = u.userId
    WHERE (
        :search IS NULL OR :search = ''
        OR LOWER(i.inspectionId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(a.assetName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.siteId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.status) LIKE LOWER(CONCAT('%', :search, '%'))
    )
    AND (:status IS NULL OR :status = '' OR i.status = :status)
    AND (:formId IS NULL OR :formId = '' OR :formId MEMBER OF i.formIds)
    AND i.scheduledDate BETWEEN :startDate AND :endDate
    AND ( inc.createdBy = :email OR inc.createdBy = :userId )
    ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC
""")
Page<Inspection> findAllForManager(
    @Param("search") String search,
    @Param("status") String status,
    @Param("formId") String formId,
    @Param("startDate") Date startDate,
    @Param("endDate") Date endDate,
    @Param("email") String email,
    @Param("userId") String userId,
    Pageable pageable);


@Query("""
    SELECT i FROM Inspection i
    JOIN Incident inc ON inc.incidentId = i.incidentId
    LEFT JOIN Asset a ON i.assetId = a.assetId
    LEFT JOIN User u ON i.inspectorId = u.userId
    WHERE (
        :search IS NULL OR :search = ''
        OR LOWER(i.inspectionId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(a.assetName) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.siteId) LIKE LOWER(CONCAT('%', :search, '%'))
        OR LOWER(i.status) LIKE LOWER(CONCAT('%', :search, '%'))
    )
    AND (:formId IS NULL OR :formId = '' OR :formId MEMBER OF i.formIds)
    AND i.scheduledDate BETWEEN :startDate AND :endDate
    AND i.status NOT IN ('COMPLETED', 'CANCELLED')
    AND i.scheduledDate <= :today
    AND ( inc.createdBy = :email OR inc.createdBy = :userId )
    ORDER BY i.scheduledDate ASC
""")
Page<Inspection> findAllDueForManager(
    @Param("search") String search,
    @Param("formId") String formId,
    @Param("startDate") Date startDate,
    @Param("endDate") Date endDate,
    @Param("today") Date today,
    @Param("email") String email,
    @Param("userId") String userId,
    Pageable pageable);


@Query("""
    SELECT i.status AS status, COUNT(i) AS count FROM Inspection i
    WHERE i.scheduledDate BETWEEN :startDate AND :endDate
    GROUP BY i.status
    """)
List<StatusCount> countStatusForAdmin(
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate);

@Query("""
    SELECT i.status AS status, COUNT(i) AS count FROM Inspection i
    JOIN Incident inc ON inc.incidentId = i.incidentId
    WHERE i.scheduledDate BETWEEN :startDate AND :endDate
    AND ( inc.createdBy = :email OR inc.createdBy = :userId )
    GROUP BY i.status
    """)
List<StatusCount> countStatusForManager(
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate,
    @Param("email")     String email,
    @Param("userId")    String userId);

@Query("""
    SELECT i.status AS status, COUNT(i) AS count FROM Inspection i
    WHERE i.scheduledDate BETWEEN :startDate AND :endDate
    AND ( i.inspectorId = :userId OR i.inspectorId = :email )
    GROUP BY i.status
    """)
List<StatusCount> countStatusForUser(
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate,
    @Param("email")     String email,
    @Param("userId")    String userId);




@Query(value = """
    SELECT date_trunc(CAST(:unit AS text), i.scheduled_date) AS period, COUNT(*) AS count
    FROM tbl_inspection i
    WHERE i.scheduled_date BETWEEN CAST(:startDate AS timestamp) AND CAST(:endDate AS timestamp)
    GROUP BY 1 ORDER BY 1
    """, nativeQuery = true)
List<InspectionReportRow> getReportForAdmin(
    @Param("unit")      String unit,
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate);

@Query(value = """
    SELECT date_trunc(CAST(:unit AS text), i.scheduled_date) AS period, COUNT(*) AS count
    FROM tbl_inspection i
    JOIN tbl_incidents inc ON inc.incident_id = i.incident_id
    WHERE i.scheduled_date BETWEEN CAST(:startDate AS timestamp) AND CAST(:endDate AS timestamp)
    AND ( inc.created_by = CAST(:email AS text) OR inc.created_by = CAST(:userId AS text) )
    GROUP BY 1 ORDER BY 1
    """, nativeQuery = true)
List<InspectionReportRow> getReportForManager(
    @Param("unit")      String unit,
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate,
    @Param("email")     String email,
    @Param("userId")    String userId);

@Query(value = """
    SELECT date_trunc(CAST(:unit AS text), i.scheduled_date) AS period, COUNT(*) AS count
    FROM tbl_inspection i
    WHERE i.scheduled_date BETWEEN CAST(:startDate AS timestamp) AND CAST(:endDate AS timestamp)
    AND ( i.inspector_id = CAST(:userId AS text) OR i.inspector_id = CAST(:email AS text) )
    GROUP BY 1 ORDER BY 1
    """, nativeQuery = true)
List<InspectionReportRow> getReportForUser(
    @Param("unit")      String unit,
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate,
    @Param("email")     String email,
    @Param("userId")    String userId);




@Query("""
    SELECT COUNT(i) FROM Inspection i
    WHERE i.completedDate IS NOT NULL
    AND i.completedDate BETWEEN :startDate AND :endDate
    """)
long countCompletedForAdmin(
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate);

@Query("""
    SELECT COUNT(i) FROM Inspection i
    JOIN Incident inc ON inc.incidentId = i.incidentId
    WHERE i.completedDate IS NOT NULL
    AND i.completedDate BETWEEN :startDate AND :endDate
    AND ( inc.createdBy = :email OR inc.createdBy = :userId )
    """)
long countCompletedForManager(
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate,
    @Param("email")     String email,
    @Param("userId")    String userId);

@Query("""
    SELECT COUNT(i) FROM Inspection i
    WHERE i.completedDate IS NOT NULL
    AND i.completedDate BETWEEN :startDate AND :endDate
    AND ( i.inspectorId = :userId OR i.inspectorId = :email )
    """)
long countCompletedForUser(
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate,
    @Param("email")     String email,
    @Param("userId")    String userId);




@Query(value = """
    SELECT * FROM tbl_inspection
    ORDER BY created_on DESC, scheduled_id DESC
    LIMIT 3
    """, nativeQuery = true)
List<Inspection> findRecentForAdmin();

@Query(value = """
    SELECT i.* FROM tbl_inspection i
    JOIN tbl_incidents inc ON inc.incident_id = i.incident_id
    WHERE ( inc.created_by = CAST(:email AS text) OR inc.created_by = CAST(:userId AS text) )
    ORDER BY i.created_on DESC, i.scheduled_id DESC
    LIMIT 3
    """, nativeQuery = true)
List<Inspection> findRecentForManager(
    @Param("email") String email,
    @Param("userId") String userId);

@Query(value = """
    SELECT * FROM tbl_inspection
    WHERE ( inspector_id = CAST(:userId AS text) OR inspector_id = CAST(:email AS text) )
    ORDER BY created_on DESC, scheduled_id DESC
    LIMIT 3
    """, nativeQuery = true)
List<Inspection> findRecentForUser(
    @Param("email") String email,
    @Param("userId") String userId);

    @Query("""
    SELECT i.status AS status, COUNT(i) AS count FROM Inspection i
    GROUP BY i.status
    """)
List<StatusCount> countStatusForAdminAllTime();

@Query("""
    SELECT i.status AS status, COUNT(i) AS count FROM Inspection i
    JOIN Incident inc ON inc.incidentId = i.incidentId
    WHERE ( inc.createdBy = :email OR inc.createdBy = :userId )
    GROUP BY i.status
    """)
List<StatusCount> countStatusForManagerAllTime(
    @Param("email")  String email,
    @Param("userId") String userId);

@Query("""
    SELECT i.status AS status, COUNT(i) AS count FROM Inspection i
    WHERE ( i.inspectorId = :userId OR i.inspectorId = :email )
    GROUP BY i.status
    """)
List<StatusCount> countStatusForUserAllTime(
    @Param("email")  String email,
    @Param("userId") String userId);




@Query("""
    SELECT COUNT(i) FROM Inspection i
    WHERE i.completedDate IS NOT NULL
    """)
long countCompletedForAdminAllTime();

@Query("""
    SELECT COUNT(i) FROM Inspection i
    JOIN Incident inc ON inc.incidentId = i.incidentId
    WHERE i.completedDate IS NOT NULL
    AND ( inc.createdBy = :email OR inc.createdBy = :userId )
    """)
long countCompletedForManagerAllTime(
    @Param("email")  String email,
    @Param("userId") String userId);

@Query("""
    SELECT COUNT(i) FROM Inspection i
    WHERE i.completedDate IS NOT NULL
    AND ( i.inspectorId = :userId OR i.inspectorId = :email )
    """)
long countCompletedForUserAllTime(
    @Param("email")  String email,
    @Param("userId") String userId);

    @Query("""
    SELECT i.scheduled AS scheduled, COUNT(i) AS count FROM Inspection i
    GROUP BY i.scheduled
    """)
List<TypeCount> countTypeForAdminAllTime();

@Query("""
    SELECT i.scheduled AS scheduled, COUNT(i) AS count FROM Inspection i
    JOIN Incident inc ON inc.incidentId = i.incidentId
    WHERE ( inc.createdBy = :email OR inc.createdBy = :userId )
    GROUP BY i.scheduled
    """)
List<TypeCount> countTypeForManagerAllTime(
    @Param("email")  String email,
    @Param("userId") String userId);

@Query("""
    SELECT i.scheduled AS scheduled, COUNT(i) AS count FROM Inspection i
    WHERE ( i.inspectorId = :userId OR i.inspectorId = :email )
    GROUP BY i.scheduled
    """)
List<TypeCount> countTypeForUserAllTime(
    @Param("email")  String email,
    @Param("userId") String userId);

    List<Inspection> findByAssetId(String assetId);
}
