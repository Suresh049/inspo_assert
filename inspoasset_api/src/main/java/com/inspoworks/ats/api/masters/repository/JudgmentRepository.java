package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Judgment;

@Repository
public interface JudgmentRepository extends BaseRepository<Judgment, String> {

	List<Judgment> findByCaseId(String caseId);

	List<Judgment> findByCaseIdAndIsFinal(String caseId, Boolean isFinal);

}
