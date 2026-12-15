package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.InspectionResponse;

@Repository
public interface InspectionResponseRepository extends BaseRepository<InspectionResponse, String> {

	List<InspectionResponse> findByInspectionId(String inspectionId);

	// void deleteByInspectionId(String inspectionId);

	 @Modifying                             
    @Transactional                         
    @Query("DELETE FROM InspectionResponse r WHERE r.inspectionId = :inspectionId")
    void deleteByInspectionId(@Param("inspectionId") String inspectionId);

@Query("SELECT r FROM InspectionResponse r WHERE r.inspectionId IN :inspectionIds")
List<InspectionResponse> findByInspectionIdIn(@Param("inspectionIds") List<String> inspectionIds);

@Query("SELECT r FROM InspectionResponse r WHERE r.inspectionId = :inspectionId AND r.formId = :formId AND r.formItemId = :formItemId")
InspectionResponse findByInspectionIdAndFormId(@Param("inspectionId")String inspectionId,@Param("formId") String formId,@Param("formItemId") String string);
@Query("SELECT r FROM InspectionResponse r WHERE r.inspectionId = :inspectionId AND r.formId = :formId")
List<InspectionResponse> findByInspectionIdAndFormId(@Param("inspectionId")String inspectionId,@Param("formId") String formId);
	
}
