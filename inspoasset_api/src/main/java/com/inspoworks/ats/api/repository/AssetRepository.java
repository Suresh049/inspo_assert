package com.inspoworks.ats.api.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.Tuple;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.inspoworks.ats.api.base.constant.QueryConstants;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.dto.AssetDTO;
import com.inspoworks.ats.api.dto.AssetDataDto;
import com.inspoworks.ats.api.masters.model.Site;
import com.inspoworks.ats.api.model.Asset;

@Repository
public interface AssetRepository extends  BaseRepository<Asset, String>, AssetRepositoryCustom {
	
//	@Query("SELECT * FROM tbl_assets asset WHERE asset.serialNumber = ?1")
	Asset findBySerialNumber(String serialNumber);
	

	
//	@Query("SELECT * FROM tbl_assets asset WHERE asset.orgId = :orgId AND asset.building = :building")
//	List<Asset> getAssetsByOrgIdAndBuilding(@Param("orgId") String orgId,@Param("building") String buildingId);


	

	
	
//	@Query(value = "SELECT  \r\n"
////			+ "manu.manufacturer_name as category, \r\n"
////			+ "aa.asset_id as asset \r\n"
//			+ " new com.inspoworks.ats.api.Projection.AssetProjection(aa.asset_id , ac.description , model.model_name , manu.manufacturer_name ) \r\n" 
////			+ "aa.* as asset,\r\n"
////			+ "ac.description as category,\r\n"
////			+ "model.model_name as model,\r\n"
////			+ "manu.manufacturer_name as manufacturer \r\n"
//			+ "FROM tbl_assets aa \r\n"
//			+ "LEFT JOIN tbl_asset_classification ac ON ac.category_id = aa.category \r\n"
//			+ "LEFT JOIN tbl_model model ON model.model_id = aa.model \r\n"
//			+ "LEFT JOIN tbl_Manufacturer manu ON manu.manufacturer_id = aa.manufacturer \r\n"
//			+ "WHERE aa.org_id = :orgId " , nativeQuery=  true)
//	public List<AssetProjection> findAssetsByOrgId(@Param("orgId") String orgId);
//	
	@Transactional(readOnly = true)
	@Query(value= QueryConstants.QUERY_ASSET_MAPPING, nativeQuery = true)
	public AssetDTO joinValueByAssets(@Param("assetId") String assetId);
 
	
	@Query(value="SELECT aa.* as asset FROM tbl_assets aa WHERE aa.asset_id = ?1 ", nativeQuery = true)
	public Tuple findByDtoClass(String assetId); 
	
    List<Asset> findByAssetIdIn(List<String> ids); 
	
	@Query(value = QueryConstants.QUERY_ASSET_DETAIL_MAPPING , nativeQuery = true)
	public List<String> findAssetDetails(String assetId);

	Asset findByAssetTag(String assetTag);

	List<Asset> findByBuilding(String id);
	
    List<Asset> findByRoom(String room);
	
	List<Asset> findByModel(String model);
	@Query("SELECT a FROM Asset a WHERE a.department = :departmentId")
    List<Asset> findAssetsByDepartment(@Param("departmentId") String departmentId);

	List<Asset> findBySite(String site);

	boolean existsByManufacturer(String manufacturer);
	
List<Asset> findByAssetState(String assetStateId);
boolean existsByAssetTypeId(String assetTypeId);
@Query(value = "SELECT * FROM tbl_assets WHERE category = :categoryId", nativeQuery = true)
List<Asset> findByCategory(@Param("categoryId") String categoryId);


@Query("SELECT a FROM Asset a WHERE " +
	       "LOWER(a.assetId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	       "LOWER(a.assetTag) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	       "LOWER(a.assetName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	       "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	       "LOWER(a.assetImage) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	       "LOWER(a.category) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	       "LOWER(a.assetState) LIKE LOWER(CONCAT('%', :search, '%')) OR " + 
	       "LOWER(a.site) LIKE LOWER(CONCAT('%', :search, '%')) " + 
	       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<Asset> findBySearchData(@Param("search")String search, Pageable pageable);

@Query(value = "SELECT a.* FROM tbl_assets a WHERE " +
        "(:search IS NULL OR :search = '' OR " +
        "LOWER(a.asset_id) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.asset_tag) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.asset_name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.serial_number) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.category) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "EXISTS (SELECT 1 FROM tbl_asset_classification ac WHERE ac.category_id = a.category " +
        "        AND LOWER(ac.description) LIKE LOWER(CONCAT('%', :search, '%'))) OR " +
        "LOWER(a.asset_state) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.site) LIKE LOWER(CONCAT('%', :search, '%'))) " +
        "AND (:categoryId IS NULL OR :categoryId = '' OR a.category = :categoryId) " +
        "AND (:assetStateId IS NULL OR :assetStateId = '' OR a.asset_state = :assetStateId) " +
        "ORDER BY COALESCE(a.modified_on, a.created_on) DESC",
       countQuery = "SELECT COUNT(*) FROM tbl_assets a WHERE " +
        "(:search IS NULL OR :search = '' OR " +
        "LOWER(a.asset_id) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.asset_tag) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.asset_name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.serial_number) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.category) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "EXISTS (SELECT 1 FROM tbl_asset_classification ac WHERE ac.category_id = a.category " +
        "        AND LOWER(ac.description) LIKE LOWER(CONCAT('%', :search, '%'))) OR " +
        "LOWER(a.asset_state) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
        "LOWER(a.site) LIKE LOWER(CONCAT('%', :search, '%'))) " +
        "AND (:categoryId IS NULL OR :categoryId = '' OR a.category = :categoryId) " +
        "AND (:assetStateId IS NULL OR :assetStateId = '' OR a.asset_state = :assetStateId)",
       nativeQuery = true)
Page<Asset> findByFilters(
        @Param("search") String search,
        @Param("categoryId") String categoryId,
        @Param("assetStateId") String assetStateId,
        Pageable pageable
);


@Query("SELECT a FROM Asset a ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<Asset> findAllPages(Pageable pageable);
boolean existsByFundingSource(String fundId);

@Query("SELECT MAX(a.assetId) FROM Asset a")
String findMaxAssetId();

boolean existsBySerialNumber(String serialNumber);

boolean existsByAssetNameIgnoreCase(String assetName);

@Query("SELECT a.assetId FROM Asset a WHERE a.assetId IN :ids")
List<String> findExistingIds(@Param("ids") List<String> ids);

@Query("SELECT new com.inspoworks.ats.api.dto.AssetDataDto(a.assetId, a.assetName) FROM Asset a WHERE a.assetId IN :assetIds")
List<AssetDataDto> findAssetDataDtosByIds(@Param("assetIds") List<String> assetIds);

@Query("SELECT a.assetName FROM Asset a WHERE a.id = :assetId")
Optional<String> findAssetNameById(@Param("assetId") String assetId);

@Query("SELECT a.depreciationMethod AS depreciationMethod, COUNT(a.assetId) AS count " +
       "FROM Asset a " +
       "WHERE a.depreciation = true AND a.depreciationMethod IS NOT NULL " +
       "GROUP BY a.depreciationMethod")
List<DepreciationMethodCount> getAssetCountByDepreciationMethod();

boolean existsByAssetNameIgnoreCaseAndAssetIdNot(String assetName, String assetId);
boolean existsBySerialNumberAndAssetIdNot(String serialNumber, String assetId);
}
