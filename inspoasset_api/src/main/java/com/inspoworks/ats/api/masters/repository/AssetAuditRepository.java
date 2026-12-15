package com.inspoworks.ats.api.masters.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.dto.AssetDTO;
import com.inspoworks.ats.api.masters.model.AssetAudit;

import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


@Repository
public interface AssetAuditRepository extends BaseRepository<AssetAudit, String>{

	AssetAudit findByAuditId(String auditId);
	
	@Query(value = "SELECT\r\n"   
			+ "b.building_name as building,\r\n"
			+ "r.room_name as room, \r\n"
			+ "s.site_name as site \r\n"
			+ "FROM tbl_asset_audit aa \r\n"
			+ "LEFT JOIN  tbl_room r ON r.room_id = :roomId \r\n"
			+ "LEFT JOIN tbl_building b ON b.building_id = :building \r\n"
			+ "LEFT JOIN tbl_site s ON s.site_id = :site \r\n"
			+ "WHERE aa.audit_id = :auditId" , nativeQuery = true)
	public AssetDTO  joinByAssetAudit(@Param("auditId") String auditId, @Param("roomId") String roomId , 
			@Param("building") String building , @Param("site")String site);


    @Query("SELECT a FROM AssetAudit a WHERE " +
           "LOWER(a.auditId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(a.auditName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(a.auditStatus) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(a.auditBy) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(a.siteId) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
    Page<AssetAudit> findBySearchData(@Param("search") String search, Pageable pageable);

    @Query("SELECT a FROM AssetAudit a ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
    Page<AssetAudit> findAllPages(Pageable pageable);

}



