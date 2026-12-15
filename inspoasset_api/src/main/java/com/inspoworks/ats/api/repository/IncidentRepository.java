package com.inspoworks.ats.api.repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.model.Incident;
import com.inspoworks.ats.api.model.StatusCount;
import com.inspoworks.ats.api.service.IncidentReportRow;

import io.swagger.v3.oas.annotations.Parameter;

@Repository
public interface IncidentRepository extends  BaseRepository<Incident, String> {
	 

	
 	public List<Incident> findByAssetId(String assetId);
  
	List<Incident> findByStatus(String status);
	@Query("SELECT count(i) FROM Incident i WHERE i.status = :status AND i.createdBy = :userId ")
	long findByOtherUserStatus(@Param("status") String status,
	                           @Param("userId") String userId);
	
	@Query("SELECT count(i) FROM Incident i WHERE i.status = :status AND i.assignTo = :userId ")
	long findByTechnicianStatus( @Param("status")String status, @Param("userId")String userId);

	@Query("SELECT i FROM Incident i WHERE i.assetId = :assetId AND i.assignTo = :assignTo AND UPPER(i.status) NOT IN ('INACTIVE', 'DELETE') ")
    Optional<Incident> findActiveByAssetIdAndAssignTo(
        @Param("assetId") String assetId,
        @Param("assignTo") String assignTo
    );

	   /**
     * MANAGER VIEW
     * Sees incidents they created (createdBy = :userId).
     * LEFT JOIN Asset  → enables search/display by assetName
     * LEFT JOIN User u → enables search by technician firstName / lastName (u = assignTo)
     */
    @Query("SELECT i FROM Incident i " +
           "LEFT JOIN Asset a ON i.assetId  = a.assetId " +
           "LEFT JOIN User  u ON i.assignTo = u.userId  " +
           "WHERE (" +
               ":search IS NULL OR :search = '' OR " +
               "LOWER(i.incidentId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.status)     LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.assetId)    LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(a.assetName)  LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.issue)      LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.note)       LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.assignTo)   LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(u.firstName)  LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(u.lastName)   LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.priority)   LIKE LOWER(CONCAT('%', :search, '%'))" +
           ") " +
           "AND i.createdOn BETWEEN :fromDate AND :toDate " +
           "AND (:status IS NULL OR :status = '' OR LOWER(i.status) LIKE LOWER(CONCAT('%', :status, '%'))) " +
           "AND UPPER(i.status) NOT IN ('INACTIVE', 'DELETE') "+
           "AND i.createdBy = :userId " +
           "ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC")
    Page<Incident> findByManagerSearchDataAndStatus(
        @Param("fromDate") Date fromDate,
        @Param("toDate")   Date toDate,
        @Param("search")   String search,
        @Param("status")   String status,
        @Param("userId")   String userId,
        Pageable pageable
    );
 
    /**
     * TECHNICIAN VIEW
     * Sees incidents assigned to them (assignTo = :userId).
     * LEFT JOIN Asset a → enables search/display by assetName
     * LEFT JOIN User  u → enables search by manager firstName / lastName (u = openedBy)
     */
    @Query("SELECT i FROM Incident i " +
           "LEFT JOIN Asset a ON i.assetId  = a.assetId " +
           "LEFT JOIN User  u ON i.createdBy = u.userId  " +
           "WHERE (" +
               ":search IS NULL OR :search = '' OR " +
               "LOWER(i.incidentId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.status)     LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.assetId)    LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(a.assetName)  LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.issue)      LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.note)       LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.assignTo)   LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(u.firstName)  LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(u.lastName)   LIKE LOWER(CONCAT('%', :search, '%')) OR " +
               "LOWER(i.priority)   LIKE LOWER(CONCAT('%', :search, '%'))" +
           ") " +
           "AND i.createdOn BETWEEN :fromDate AND :toDate " +
           "AND (:status IS NULL OR :status = '' OR LOWER(i.status) LIKE LOWER(CONCAT('%', :status, '%'))) " +
           "AND UPPER(i.status) NOT IN ('INACTIVE', 'DELETE') " +
           "AND i.assignTo = :userId " +
           "ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC")
    Page<Incident> findByTechnicianSearchDataAndStatus(
        @Param("fromDate") Date fromDate,
        @Param("toDate")   Date toDate,
        @Param("search")   String search,
        @Param("status")   String status,
        @Param("userId")   String userId,
        Pageable pageable
    );

    @Query("""
    	    SELECT DISTINCT i
    	    FROM Incident i
    	    WHERE i.createdBy = :userId
    	       OR i.assignTo = :userId
    	""")
    	List<Incident> findVisibleIncidents(@Param("userId") String userId);

	// @Query("SELECT i FROM Incident i WHERE i.assetId = :assetId AND i.incidentType = :incidentType AND i.status NOT IN ('CLOSE') ")
	// public List<Incident> findByAssetIncidentType(@Param("assetId") String assetId,@Param("incidentType") String incidentType);

	@Query("SELECT i FROM Incident i WHERE i.createdOn BETWEEN :fromDate AND :toDate")
	public List<Incident> findByCreatedOnDuration(
	    @Param("fromDate") Date fromDate,
	    @Param("toDate")   Date toDate
	);

@Query("""
                SELECT i FROM Incident i
                WHERE i.assetId = :assetId
                AND i.incidentType = :incidentType
                AND i.status NOT IN ('COMPLETED', 'CANCELLED', 'INACTIVE', 'CLOSED')
            """)
    List<Incident> findByAssetIncidentType(
            @Param("assetId") String assetId,
            @Param("incidentType") String incidentType);

@Query("""
        SELECT i FROM Incident i
        WHERE i.assetId = :assetId
        AND i.incidentType = :incidentType
        AND UPPER(i.status) NOT IN ('COMPLETED', 'CANCELLED', 'INACTIVE', 'CLOSED','DELETE')
        AND i.createdBy = :createdBy
    """)
List<Incident> findByAssetIncidentTypeAndCreatedBy(
    @Param("assetId") String assetId,
    @Param("incidentType") String incidentType,
    @Param("createdBy") String createdBy);

@Query(value = "SELECT * FROM tbl_incidents WHERE created_on = CAST(:date AS date) AND incident_type = :incidentType AND asset_id = :assetIds AND created_by = :createdBy", nativeQuery = true)
public List<Incident> checkCurrentDateData(@Param("date") Date date, @Param("incidentType") String incidentType, @Param("assetIds") String assetIds, @Param("createdBy") String createdBy);

@Query("SELECT i FROM Incident i JOIN i.formIds f WHERE f = :formId AND i.status NOT IN ('Closed', 'Cancelled')")
List<Incident> findActiveIncidentsByFormId(@Param("formId") String formId);

@Query("SELECT i FROM Incident i " +
       "LEFT JOIN Asset a ON i.assetId  = a.assetId " +
       "LEFT JOIN User  u ON i.assignTo = u.userId  " +
       "WHERE (" +
           ":search IS NULL OR :search = '' OR " +
           "LOWER(i.incidentId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(i.status)     LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(i.assetId)    LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(a.assetName)  LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(i.issue)      LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(i.note)       LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(i.assignTo)   LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(u.firstName)  LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(u.lastName)   LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(i.priority)   LIKE LOWER(CONCAT('%', :search, '%'))" +
       ") " +
       "AND i.createdOn BETWEEN :fromDate AND :toDate " +
       "AND (:status IS NULL OR :status = '' OR LOWER(i.status) LIKE LOWER(CONCAT('%', :status, '%'))) " +
       "AND UPPER(i.status) NOT IN ('INACTIVE', 'DELETE') " +
       "ORDER BY COALESCE(i.modifiedOn, i.createdOn) DESC")
Page<Incident> findAllActiveIncidents(
    @Param("fromDate") Date fromDate,
    @Param("toDate")   Date toDate,
    @Param("search")   String search,
    @Param("status")   String status,
    Pageable pageable
);


@Query("SELECT i.status AS status, COUNT(i) AS count FROM Incident i " +
       "WHERE (CAST(:startDate AS Timestamp) IS NULL OR i.createdOn >= CAST(:startDate AS Timestamp)) " +
       "AND (CAST(:endDate AS Timestamp) IS NULL OR i.createdOn <= CAST(:endDate AS Timestamp)) " +
       "AND (CAST(:search AS String) = '' OR LOWER(i.issue) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%'))) " +
       "GROUP BY i.status")
List<StatusCount> countAllActiveIncidentsByStatus(
        @Param("startDate") Date startDate, @Param("endDate") Date endDate, @Param("search") String search);

@Query("SELECT i.status AS status, COUNT(i) AS count FROM Incident i " +
       "WHERE (CAST(:startDate AS Timestamp) IS NULL OR i.createdOn >= CAST(:startDate AS Timestamp)) " +
       "AND (CAST(:endDate AS Timestamp) IS NULL OR i.createdOn <= CAST(:endDate AS Timestamp)) " +
       "AND (CAST(:search AS String) = '' OR LOWER(i.issue) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%'))) " +
       "AND i.assignTo = :userId " +
       "GROUP BY i.status")
List<StatusCount> countByTechnicianStatus(
        @Param("startDate") Date startDate, @Param("endDate") Date endDate,
        @Param("search") String search, @Param("userId") String userId);

@Query("SELECT i.status AS status, COUNT(i) AS count FROM Incident i " +
       "WHERE (CAST(:startDate AS Timestamp) IS NULL OR i.createdOn >= CAST(:startDate AS Timestamp)) " +
       "AND (CAST(:endDate AS Timestamp) IS NULL OR i.createdOn <= CAST(:endDate AS Timestamp)) " +
       "AND (CAST(:search AS String) = '' OR LOWER(i.issue) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%'))) " +
       "AND i.createdBy = :userEmail " +
       "GROUP BY i.status")
List<StatusCount> countByManagerStatus(
        @Param("startDate") Date startDate, @Param("endDate") Date endDate,
        @Param("search") String search, @Param("userEmail") String userEmail);


  
        @Query(value = "SELECT date_trunc(CAST(:unit AS text), i.created_on) AS period, COUNT(*) AS count " +
        "FROM tbl_incidents i " +
        "WHERE (CAST(:incidentType AS text) = '' OR UPPER(i.incident_type) = UPPER(CAST(:incidentType AS text))) " +
        "AND i.created_on BETWEEN CAST(:startDate AS timestamp) AND CAST(:endDate AS timestamp) " +
        "AND UPPER(i.status) NOT IN ('INACTIVE', 'DELETE') " +
        "GROUP BY 1 ORDER BY 1",
        nativeQuery = true)
List<IncidentReportRow> getIncidentReportForAdmin(
        @Param("unit")         String unit,
        @Param("incidentType") String incidentType,
        @Param("startDate")    Date startDate,
        @Param("endDate")      Date endDate);


@Query(value = "SELECT date_trunc(CAST(:unit AS text), i.created_on) AS period, COUNT(*) AS count " +
        "FROM tbl_incidents i " +
        "WHERE (CAST(:incidentType AS text) = '' OR UPPER(i.incident_type) = UPPER(CAST(:incidentType AS text))) " +
        "AND i.created_on BETWEEN CAST(:startDate AS timestamp) AND CAST(:endDate AS timestamp) " +
        "AND UPPER(i.status) NOT IN ('INACTIVE', 'DELETE') " +
        "AND (i.created_by = CAST(:userId AS text) OR i.created_by = CAST(:userEmail AS text) OR i.assign_to = CAST(:userId AS text)) " +
        "GROUP BY 1 ORDER BY 1",
        nativeQuery = true)
List<IncidentReportRow> getIncidentReportForUser(
        @Param("unit")         String unit,
        @Param("incidentType") String incidentType,
        @Param("startDate")    Date startDate,
        @Param("endDate")      Date endDate,
        @Param("userId")       String userId,
        @Param("userEmail")    String userEmail);


@Query(value = """
    SELECT UPPER(incident_type) AS incidentType, COUNT(*) AS count
    FROM tbl_incidents
    WHERE created_on BETWEEN CAST(:startDate AS timestamp) AND CAST(:endDate AS timestamp)
    AND UPPER(status) NOT IN ('INACTIVE', 'DELETE')
    GROUP BY UPPER(incident_type)
    """, nativeQuery = true)
List<Object[]> countByIncidentTypeForAdmin(
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate);


@Query(value = """
    SELECT UPPER(incident_type) AS incidentType, COUNT(*) AS count
    FROM tbl_incidents
    WHERE created_on BETWEEN CAST(:startDate AS timestamp) AND CAST(:endDate AS timestamp)
    AND UPPER(status) NOT IN ('INACTIVE', 'DELETE')
    AND (created_by = CAST(:userId AS text) OR created_by = CAST(:userEmail AS text)
         OR assign_to = CAST(:userId AS text))
    GROUP BY UPPER(incident_type)
    """, nativeQuery = true)
List<Object[]> countByIncidentTypeForUser(
    @Param("startDate") Date startDate,
    @Param("endDate")   Date endDate,
    @Param("userId")    String userId,
    @Param("userEmail") String userEmail);

@Query(value = """
    SELECT UPPER(status) AS status, COUNT(*) AS count
    FROM tbl_incidents
    WHERE created_on BETWEEN CAST(:startDate AS timestamp) AND CAST(:endDate AS timestamp)
    AND (CAST(:incidentType AS text) = '' OR UPPER(incident_type) = UPPER(CAST(:incidentType AS text)))
    AND UPPER(status) NOT IN ('INACTIVE', 'DELETE')
    GROUP BY UPPER(status)
    """, nativeQuery = true)
List<Object[]> countByStatusForAdmin(
    @Param("incidentType") String incidentType,
    @Param("startDate")    Date startDate,
    @Param("endDate")      Date endDate);


@Query(value = """
    SELECT UPPER(status) AS status, COUNT(*) AS count
    FROM tbl_incidents
    WHERE created_on BETWEEN CAST(:startDate AS timestamp) AND CAST(:endDate AS timestamp)
    AND (CAST(:incidentType AS text) = '' OR UPPER(incident_type) = UPPER(CAST(:incidentType AS text)))
    AND UPPER(status) NOT IN ('INACTIVE', 'DELETE')
    AND (created_by = CAST(:userId AS text) OR created_by = CAST(:userEmail AS text)
         OR assign_to = CAST(:userId AS text))
    GROUP BY UPPER(status)
    """, nativeQuery = true)
List<Object[]> countByStatusForUser(
    @Param("incidentType") String incidentType,
    @Param("startDate")    Date startDate,
    @Param("endDate")      Date endDate,
    @Param("userId")       String userId,
    @Param("userEmail")    String userEmail);

    @Query(value = """
    SELECT * FROM tbl_incidents
    WHERE UPPER(status) NOT IN ('INACTIVE', 'DELETE')
    AND UPPER(incident_type) IN ('SCHEDULED', 'NON_SCHEDULED')
    ORDER BY created_on DESC
    LIMIT 3
    """, nativeQuery = true)
List<Incident> findRecentIncidentsForAdmin();

@Query(value = """
    SELECT * FROM tbl_incidents
    WHERE UPPER(status) NOT IN ('INACTIVE', 'DELETE')
    AND UPPER(incident_type) IN ('SCHEDULED', 'NON_SCHEDULED')
    AND (created_by = CAST(:userId AS text) OR created_by = CAST(:userEmail AS text)
         OR assign_to = CAST(:userId AS text))
    ORDER BY created_on DESC
    LIMIT 3
    """, nativeQuery = true)
List<Incident> findRecentIncidentsForUser(
    @Param("userId") String userId,
    @Param("userEmail") String userEmail);

  

@Query("SELECT i.incidentType, COUNT(i) FROM Incident i  WHERE i.status <> 'DELETE' GROUP BY i.incidentType")
List<Object[]> countByIncidentTypeForAdminNoDates();

@Query("""
    SELECT i.incidentType, COUNT(i) FROM Incident i
    WHERE i.assignTo = :userId OR i.createdBy = :userEmail
    GROUP BY i.incidentType
    """)
List<Object[]> countByIncidentTypeForUserNoDates(
    @Param("userId")    String userId,
    @Param("userEmail") String userEmail);



@Query("SELECT i.status, COUNT(i) FROM Incident i  WHERE i.status <> 'DELETE' GROUP BY i.status")
List<Object[]> countByStatusForAdminNoDates();

@Query("""
    SELECT i.status, COUNT(i) FROM Incident i
    WHERE i.assignTo = :userId OR i.createdBy = :userEmail
    GROUP BY i.status
    """)
List<Object[]> countByStatusForUserNoDates(
    @Param("userId")    String userId,
    @Param("userEmail") String userEmail);


@Query(value = """
    SELECT DATE_TRUNC('month', created_on) AS period, COUNT(*) AS count
    FROM tbl_incidents
    WHERE UPPER(status) NOT IN ('DELETE','INACTIVE')
    GROUP BY DATE_TRUNC('month', created_on)
    ORDER BY period
    """, nativeQuery = true)
List<IncidentReportRow> getDashboardReportForAdmin();

@Query(value = """
    SELECT DATE_TRUNC('month', created_on) AS period, COUNT(*) AS count
    FROM tbl_incidents
     WHERE UPPER(status) NOT IN ('DELETE','INACTIVE')
      AND (
            assign_to = :userId
            OR created_by = :userEmail
          )
    GROUP BY DATE_TRUNC('month', created_on)
    ORDER BY period
    """, nativeQuery = true)
List<IncidentReportRow> getDashboardReportForUser(
    @Param("userId")    String userId,
    @Param("userEmail") String userEmail);
}
