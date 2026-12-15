package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetAttributeDefinition;

import java.util.Optional;

public interface AssetAttributeDefinitionRepository extends BaseRepository<AssetAttributeDefinition, String> {

    

    List<AssetAttributeDefinition> findByStatus(String status);

    @Query("SELECT d FROM AssetAttributeDefinition d WHERE  d.status = 'ACTIVE' AND (d.categoryId IS NULL OR d.categoryId = :categoryId) ORDER BY d.sortOrder, d.displayName")
    List<AssetAttributeDefinition> findByApplicableToCategory( @Param("categoryId") String categoryId);

    // boolean existsByAttributeCode(String attributeCode);
	boolean existsByAttributeCodeAndAssetTypeIdAndCategoryId(
    String attributeCode, String assetTypeId, String categoryId
);
boolean existsByAttributeCodeAndAssetTypeIdAndCategoryIdAndStatusIgnoreCase(
    String attributeCode, String assetTypeId, String categoryId, String status
);

    boolean existsByAttributeCodeAndAttributeDefinitionIdNot(String attributeCode, String excludeId);


List<AssetAttributeDefinition> findAllByStatusNot(String status);

List<AssetAttributeDefinition> findByAssetTypeIdAndStatusNot(String assetTypeId, String status);

List<AssetAttributeDefinition> findByCategoryIdAndStatusNot(String categoryId, String status);

Optional<AssetAttributeDefinition> findByAttributeDefinitionIdAndStatusNot(
    String id, String status
);

@Query("SELECT a FROM AssetAttributeDefinition a " +
       "WHERE a.status != 'DEPRECATED' " +
       "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "a.createdOn DESC, a.attributeDefinitionId DESC")
Page<AssetAttributeDefinition> findAllPages(Pageable pageable);

@Query("SELECT a FROM AssetAttributeDefinition a WHERE " +
       "a.status != 'DEPRECATED' AND (" +
       "LOWER(a.attributeDefinitionId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.attributeCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.displayName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.dataType) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.unit) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.allowedValues) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.status) LIKE LOWER(CONCAT('%', :search, '%'))) " +
       "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "a.createdOn DESC, a.attributeDefinitionId DESC")
Page<AssetAttributeDefinition> findBySearchData(@Param("search") String search, Pageable pageable);

@Query("SELECT a FROM AssetAttributeDefinition a WHERE " +
       "(:search IS NULL OR :search = '' OR " +
       " LOWER(a.attributeDefinitionId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       " LOWER(a.attributeCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       " LOWER(a.displayName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       " LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       " LOWER(a.dataType) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       " LOWER(a.unit) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       " LOWER(a.allowedValues) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       " LOWER(a.status) LIKE LOWER(CONCAT('%', :search, '%'))) " +
       "AND (:assetTypeId IS NULL OR :assetTypeId = '' OR a.assetTypeId = :assetTypeId) " +
       "AND (:categoryId IS NULL OR :categoryId = '' OR a.categoryId = :categoryId) " +
       "AND (:status IS NULL OR :status = '' OR a.status = :status) " +
       "AND a.status != 'DEPRECATED' " +
       "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "a.createdOn DESC, a.attributeDefinitionId DESC")
Page<AssetAttributeDefinition> findWithFilters(
        @Param("search") String search,
        @Param("assetTypeId") String assetTypeId,
        @Param("categoryId") String categoryId,
        @Param("status") String status,
        Pageable pageable
);
}
