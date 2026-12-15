package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.ApprovalWorkflow;

@Repository
public interface ApprovalWorkflowRepository extends BaseRepository<ApprovalWorkflow, String> {

	List<ApprovalWorkflow> findByIsActive(Boolean isActive);

	List<ApprovalWorkflow> findByWorkflowType(String workflowType);

}
