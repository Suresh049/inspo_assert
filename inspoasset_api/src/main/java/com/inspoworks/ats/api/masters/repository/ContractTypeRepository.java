package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.ContractType;
import com.inspoworks.ats.api.masters.model.Make;


@Repository
public interface ContractTypeRepository extends BaseRepository<ContractType, String>{

	List<ContractType> findByDescription(String description);

		@Query("SELECT c.contractTypeId FROM ContractType c ORDER BY c.contractTypeId DESC")
List<String> findTopId(Pageable pageable);
@Query("SELECT MAX(c.contractTypeId) FROM ContractType c")
String findMaxId();

@Query(value = "SELECT contract_type_id FROM public.tbl_contract_type " +
               "WHERE contract_type_id ~ '^CTY[0-9]+$' " + 
               "ORDER BY LENGTH(contract_type_id) DESC, contract_type_id DESC " +
               "LIMIT 1", nativeQuery = true)
String findLatestCTYId();
boolean existsById(String contractTypeId);
List<ContractType> findByStatusIgnoreCase(String status);

 boolean existsByContractTypeNameIgnoreCase(String contractTypeName);

    boolean existsByContractTypeNameIgnoreCaseAndStatusIgnoreCase(String contractTypeName, String status);

    boolean existsByContractTypeNameIgnoreCaseAndAssetTypeIdAndCategoryAndStatusIgnoreCase(
        String contractTypeName, String assetTypeId, String category, String status);

    boolean existsByContractTypeNameIgnoreCaseAndAssetTypeIdAndCategory(
        String contractTypeName, String assetTypeId, String category);

    boolean existsByContractTypeNameIgnoreCaseAndContractTypeIdNot(
        String contractTypeName, String contractTypeId);

    boolean existsByContractTypeNameIgnoreCaseAndAssetTypeIdAndCategoryAndContractTypeIdNot(
        String contractTypeName, String assetTypeId, String category, String contractTypeId);

	// 	@Query("SELECT c FROM ContractType c ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
    // Page<ContractType> findAllPages(Pageable pageable);

	@Query("SELECT c FROM ContractType c WHERE (c.status IS NULL OR c.status != 'DELETE') " +
       "ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
Page<ContractType> findAllPages(Pageable pageable);

@Query("SELECT c FROM ContractType c " +
       "WHERE (c.status IS NULL OR c.status != 'DELETE') AND " +
       "(:search IS NULL OR TRIM(:search) = '' OR (" +
       "LOWER(TRIM(c.contractTypeName)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
       "LOWER(TRIM(c.category)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
       "LOWER(TRIM(c.description)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
       "LOWER(TRIM(c.status)) LIKE LOWER(CONCAT('%', TRIM(:search), '%'))" +
       ")) " +
       "ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
Page<ContractType> search(@Param("search") String search, Pageable pageable);

}
