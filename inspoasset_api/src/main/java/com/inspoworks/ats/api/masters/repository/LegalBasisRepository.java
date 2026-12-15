package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.LegalBasis;

@Repository
public interface LegalBasisRepository extends BaseRepository<LegalBasis, String> {

	List<LegalBasis> findByCaseId(String caseId);

	List<LegalBasis> findByCaseIdAndIsActive(String caseId, Boolean isActive);

}
