package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.InspectionFormItem;

@Repository
public interface InspectionFormItemRepository extends BaseRepository<InspectionFormItem, Integer> {

	List<InspectionFormItem> findByFormIdOrderBySequenceAsc(String formId);
	

	void deleteByFormId(String formId);


	@Query("SELECT f FROM InspectionFormItem AS f WHERE f.formId = :formId")
	List<InspectionFormItem> findByFormIdList(@Param("formId") String formId);
}
