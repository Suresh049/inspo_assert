package com.inspoworks.ats.api.masters.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetClassification;


@Repository
public interface AssetClassificationRepository extends BaseRepository<AssetClassification, String> {

	List<AssetClassification> findByDescription(String description);

	@Query(value = "SELECT aa.* as assetClassification FROM tbl_asset_classification aa WHERE aa.category_id=?1", nativeQuery = true)
	List<AssetClassification> findByDepartMentIdAndSiteId(String categoryId);

	List<AssetClassification> findByAssetTypeId(String assetTypeId);
    Optional<AssetClassification> findFirstByCategoryId(String categoryId);
	List<AssetClassification> findByDescriptionIgnoreCase(String description);

	List<AssetClassification> findByAssetTypeIdIn(List<String> assetTypeIds);
	List<AssetClassification> findByAssetTypeIdInAndStatusIgnoreCase(List<String> assetTypeIds, String status);
	List<AssetClassification> findByAssetType_Id(String assetTypeId);
	List<AssetClassification> findByAssetType_IdAndStatusIgnoreCase(String assetTypeId, String status);
	

	@Query("SELECT a FROM AssetClassification a WHERE " +
           "a.status != 'DELETE' AND " +
           "(LOWER(a.categoryId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<AssetClassification> findBySearchData(@Param("search") String search, Pageable pageable);

@Query("SELECT a FROM AssetClassification a WHERE " +
           "a.status != 'DELETE' " +
           "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<AssetClassification> findAllPages(Pageable pageable);
	boolean existsByAssetTypeId(String assetTypeId);
	List<AssetClassification> findByStatusIgnoreCase(String status);
	List<AssetClassification> findByDescriptionIgnoreCaseAndStatusIgnoreCase(String description, String status);
}
