package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.ApprovalStep;

@Repository
public interface ApprovalStepRepository extends BaseRepository<ApprovalStep, String> {

	List<ApprovalStep> findByWorkflowId(String workflowId);

	List<ApprovalStep> findByWorkflowIdOrderByStepOrder(String workflowId);

	@Query("SELECT as FROM ApprovalStep as WHERE as.workflowId = :workflowId AND as.stepOrder = :stepOrder")
	ApprovalStep findByWorkflowIdAndStepOrder(@Param("workflowId") String workflowId, @Param("stepOrder") Integer stepOrder);

}
