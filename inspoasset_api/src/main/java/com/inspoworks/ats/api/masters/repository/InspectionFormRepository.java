package com.inspoworks.ats.api.masters.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.dto.FormDto;
import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.model.InspectionForm;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.repository.query.Param;

@Repository
public interface InspectionFormRepository extends BaseRepository<InspectionForm, String> {

	List<InspectionForm> findByStatus(String status);

	boolean existsByNameIgnoreCase(String name);

	@Query("SELECT f.formId FROM InspectionForm f ORDER BY f.formId DESC")
	List<String> findAllFormIdsSorted(Pageable pageable);

	@Query("SELECT MAX(CAST(SUBSTRING(f.formId, 4) AS int)) FROM InspectionForm f")
	Integer findMaxFormIdNumber();

	@Query(value = """
			SELECT f.* FROM tbl_inspection_form f
			WHERE (:search IS NULL
			    OR LOWER(f.form_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
			    OR LOWER(f.name::text) LIKE LOWER(CONCAT('%', :search, '%'))
			    OR LOWER(f.description::text) LIKE LOWER(CONCAT('%', :search, '%')))
			AND (:status IS NULL OR LOWER(f.status::text) = LOWER(:status))
			AND f.status != 'DELETE'
			ORDER BY COALESCE(f.modified_on, f.created_on) DESC
			""", countQuery = """
			SELECT COUNT(*) FROM tbl_inspection_form f
			WHERE (:search IS NULL
			    OR LOWER(f.form_id::text) LIKE LOWER(CONCAT('%', :search, '%'))
			    OR LOWER(f.name::text) LIKE LOWER(CONCAT('%', :search, '%'))
			    OR LOWER(f.description::text) LIKE LOWER(CONCAT('%', :search, '%')))
			AND (:status IS NULL OR LOWER(f.status::text) = LOWER(:status))
			AND f.status != 'DELETE'
			""", nativeQuery = true)
	Page<InspectionForm> findByFilters(@Param("search") String search, @Param("status") String status,
			Pageable pageable);

	@Query("SELECT f FROM InspectionForm f WHERE :assetId IN elements(f.assetIds) AND status NOT IN ('DELETE')")
	List<InspectionForm> findByAssetId(@Param("assetId") String assetId);

	@Query("SELECT new com.inspoworks.ats.api.dto.FormDto(f.formId,f.name,f.description) FROM InspectionForm f WHERE f.formId IN ( :formIds)")
	List<FormDto> getIncidentForms(@Param("formIds") List<String> formIds);

	@Query(value = """
			SELECT STRING_AGG(f.name, ', ')
			FROM tbl_inspection_form f
			WHERE f.form_id IN (:formIds)
			""", nativeQuery = true)
	String findByFormName(@Param("formIds") List<String> formIds);

	InspectionForm findByNameIgnoreCase(String name);

}
