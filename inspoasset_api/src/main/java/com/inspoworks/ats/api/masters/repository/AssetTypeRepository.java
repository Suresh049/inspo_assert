package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.dto.AssetTypeCountDTO;
import com.inspoworks.ats.api.masters.model.AssetType;
import java.util.Optional;


@Repository
public interface AssetTypeRepository extends BaseRepository<AssetType, String>{


	List<AssetType> findByAssetType(String assetType);

    List<AssetType> findByAssetTypeIgnoreCase(String assetType);
    List<AssetType> findByAssetTypeIgnoreCaseAndStatusIgnoreCase(String assetType, String status);

    // @Query("SELECT a FROM AssetType a WHERE " +
 	//        "LOWER(a.id) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	//        "LOWER(a.assetType) LIKE LOWER(CONCAT('%', :search, '%')) " +
 	//        "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	// Page<AssetType> findBySearchData(@Param("search") String search, Pageable pageable);

    // @Query("SELECT a FROM AssetType a ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	// Page<AssetType> findAllPages(Pageable pageable);
	@Query(value = "SELECT COALESCE(MAX(CAST(REGEXP_REPLACE(id, '[^0-9]', '', 'g') AS INTEGER)), 0) FROM tbl_asset_type WHERE id ~ '^ATY[0-9]+$'", nativeQuery = true)
int findMaxAssetTypeSequence();
 Optional<AssetType> findByIdAndStatus(String id, String status);

    List<AssetType> findAllByStatus(String status);

	@Query("SELECT a FROM AssetType a WHERE a.status = 'Active' " +
       "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "a.createdOn DESC, a.id DESC")
Page<AssetType> findAllPages(Pageable pageable);

@Query("SELECT a FROM AssetType a WHERE a.status = 'Active' AND " +
       "LOWER(a.assetType) LIKE LOWER(CONCAT('%', :search, '%')) " +
       "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "a.createdOn DESC, a.id DESC")
Page<AssetType> findBySearchData(@Param("search") String search, Pageable pageable);

List<AssetType> findByStatusIgnoreCase(String status);

@Query("""
        SELECT new com.inspoworks.ats.api.masters.dto.AssetTypeCountDTO(
            at.id, at.assetType, COUNT(a.assetId))
        FROM AssetType at
        LEFT JOIN Asset a ON a.assetTypeId = at.id
        GROUP BY at.id, at.assetType
        """)
List<AssetTypeCountDTO> findAllWithAssetCount();

@Query("""
        SELECT new com.inspoworks.ats.api.masters.dto.AssetTypeCountDTO(
            at.id, at.assetType, COUNT(a.assetId))
        FROM AssetType at
        LEFT JOIN Asset a ON a.assetTypeId = at.id
        WHERE LOWER(at.assetType) LIKE LOWER(CONCAT('%', :search, '%'))
        GROUP BY at.id, at.assetType
        """)
List<AssetTypeCountDTO> findWithAssetCountBySearch(@Param("search") String search);
	
}
