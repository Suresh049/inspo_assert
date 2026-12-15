package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.ApprovalAction;

@Repository
public interface ApprovalActionRepository extends BaseRepository<ApprovalAction, String> {

	List<ApprovalAction> findByRequestId(String requestId);

	List<ApprovalAction> findByRequestIdOrderByActionDateDesc(String requestId);

	List<ApprovalAction> findByActionBy(String userId);

	List<ApprovalAction> findByStepId(String stepId);

}
