package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.CaseAssetMapping;

@Repository
public interface CaseAssetMappingRepository extends BaseRepository<CaseAssetMapping, String> {

	List<CaseAssetMapping> findByCaseId(String caseId);

	List<CaseAssetMapping> findByAssetId(String assetId);

	CaseAssetMapping findByCaseIdAndAssetId(String caseId, String assetId);

	List<CaseAssetMapping> findByCaseIdAndStatus(String caseId, String status);

	List<CaseAssetMapping> findByAssetIdAndStatus(String assetId, String status);

}
