package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetType;
import com.inspoworks.ats.api.masters.model.Make;
import com.inspoworks.ats.api.masters.model.Model;


@Repository
public interface ModelRepository extends BaseRepository<Model, String>{

	Model findByModelCode(String id);

	@Query("SELECT m FROM Model m " +
		       "WHERE LOWER(TRIM(m.modelName)) = LOWER(TRIM(:modelName))")
	List<Model> findByModelName(@Param("modelName") String modelName);

	@Query("SELECT m FROM Model m " +
		       "WHERE LOWER(TRIM(m.modelName)) = LOWER(TRIM(:modelName)) AND LOWER(TRIM(m.modelCode)) = LOWER(TRIM(:modelCode))")
	List<Model> findByModelNameAndModelCodeNot(@Param("modelName")String modelName,@Param("modelCode") String modelCode);

	List<Model> findByStatus(String status);
	List<Model> findByStatusIgnoreCase(String status);
	List<Model> findByModelNameIgnoreCaseAndStatusIgnoreCase(String modelName, String status);
	
// @Query("SELECT m.modelCode FROM Model m ORDER BY m.modelCode DESC")
// List<String> findTopModelCode();

@Query("SELECT m FROM Model m " +
       "WHERE m.status != 'DELETE' AND " +
       "(:search IS NULL OR TRIM(:search) = '' OR (" +
       "LOWER(TRIM(m.modelCode)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
       "LOWER(TRIM(m.modelName)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
       "LOWER(TRIM(m.makeCode)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
       "LOWER(TRIM(m.status)) LIKE LOWER(CONCAT('%', TRIM(:search), '%'))" +
       ")) " +
       "ORDER BY COALESCE(m.modifiedOn, m.createdOn) DESC")
Page<Model> search(
        @Param("search") String search,
        Pageable pageable
);
	List<Model> findByModelNameIgnoreCase(String modelName);

@Query("SELECT m.modelCode FROM Model m WHERE m.modelCode LIKE 'MDL%' " +
       "ORDER BY LENGTH(m.modelCode) DESC, m.modelCode DESC")
List<String> findTopModelCode();


boolean existsByModelCode(String modelCode);
}
