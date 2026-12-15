package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Building;

import java.util.Optional;

@Repository
public interface BuildingRepository extends BaseRepository<Building, String>{

	List<Building> findByBuildingName(String buildingName);
	
	List<Building> findBySiteIdIn(List<String> sites);

	List<Building> findBySiteId(String siteId);
	
	
	@Query(value="Select loc.* as building from tbl_building loc WHERE loc.building_id = ?1 and loc.site_id=?2 ", nativeQuery = true)
	List<Building> findBySiteIdAndBuildingId(String buildingId,String siteId);

	@Query(value="Select * from tbl_building",nativeQuery = true)
	List<Building> findByAll();

	@Query("SELECT b FROM Building b " +
		       "WHERE LOWER(TRIM(b.buildingName)) = LOWER(TRIM(:buildingName)) " +
		       "AND LOWER(TRIM(b.siteId)) = LOWER(TRIM(:siteId))")
		List<Building> findByBuildingNameAndSiteId(
		        @Param("buildingName") String buildingName,
		        @Param("siteId") String siteId);

				@Query(value = """
                               SELECT b.* FROM tbl_building b
                               LEFT JOIN tbl_site s ON s.site_id IN (:siteIds) OR s.site_name IN (:siteIds)
                               WHERE b.site_id = s.site_id OR b.site_id = s.site_name
                               """, nativeQuery = true)
List<Building> findBySiteIdOrSiteName(@Param("siteIds") List<String> siteIds);

@Query(value = """
                SELECT b.* FROM tbl_building b
                LEFT JOIN tbl_site s ON s.site_id IN (:siteIds) OR s.site_name IN (:siteIds)
                WHERE (b.site_id = s.site_id OR b.site_id = s.site_name)
                AND LOWER(b.status) = LOWER(:status)
                """, nativeQuery = true)
List<Building> findBySiteIdOrSiteNameAndStatusIgnoreCase(
        @Param("siteIds") List<String> siteIds,
        @Param("status") String status);
@Query("SELECT b FROM Building b WHERE b.siteId = :siteId OR b.siteId = :siteName")
List<Building> findBySiteIdOrSiteName(@Param("siteId") String siteId, @Param("siteName") String siteName);

 boolean existsByBuildingNameAndSiteId(String buildingName, String siteId);
  
 @Query("SELECT MAX(b.buildingId) FROM Building b")
    String getMaxBuildingId();
    
boolean existsByBuildingNameIgnoreCaseAndSiteIdIgnoreCase(String buildingName, String siteId);
List<Building> findByBuildingNameIgnoreCaseAndSiteIdIgnoreCase(String buildingName, String siteId);
List<Building> findByBuildingNameIgnoreCase(String buildingName);

@Query(value = "SELECT MAX(CAST(SUBSTRING(building_id FROM 4) AS INTEGER)) FROM tbl_building", nativeQuery = true)
Integer getMaxBuildingNumber();

@Query("SELECT b FROM Building b WHERE " +
       "b.status != 'DELETE' AND (" +
       "LOWER(b.buildingName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(b.buildingId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(b.siteId) LIKE LOWER(CONCAT('%', :search, '%'))) " +
       "ORDER BY COALESCE(b.modifiedOn, b.createdOn) DESC")
Page<Building> findBySearchData(String search, Pageable pageable);

@Query("SELECT b FROM Building b WHERE " +
       "b.status != 'DELETE' " +
       "ORDER BY COALESCE(b.modifiedOn, b.createdOn) DESC")
Page<Building> findAllPages(Pageable pageable);

List<Building> findAllByStatus(String status);

@Query("SELECT b FROM Building b WHERE b.buildingId = :buildingId AND b.status = :status")
Optional<Building> findByBuildingIdAndStatus(@Param("buildingId") String buildingId, @Param("status") String status);

List<Building> findByStatusIgnoreCase(String status);
}
