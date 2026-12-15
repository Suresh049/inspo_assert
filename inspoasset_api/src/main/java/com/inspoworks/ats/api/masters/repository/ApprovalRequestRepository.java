package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.ApprovalRequest;

@Repository
public interface ApprovalRequestRepository extends BaseRepository<ApprovalRequest, String> {

	List<ApprovalRequest> findByAssetId(String assetId);

	List<ApprovalRequest> findByAssetIdOrderByRequestedDateDesc(String assetId);

	List<ApprovalRequest> findByStatus(String status);

	@Query("SELECT ar FROM ApprovalRequest ar WHERE ar.status = 'PENDING' AND ar.currentStepOrder IN (SELECT as.stepOrder FROM ApprovalStep as WHERE as.workflowId = ar.workflowId AND as.approverId = :userId)")
	List<ApprovalRequest> findPendingApprovalsForUser(@Param("userId") String userId);

	@Query("SELECT ar FROM ApprovalRequest ar WHERE ar.status = 'PENDING' AND ar.currentStepOrder IN (SELECT as.stepOrder FROM ApprovalStep as WHERE as.workflowId = ar.workflowId AND as.approverType = 'ROLE' AND as.approverId = :roleId)")
	List<ApprovalRequest> findPendingApprovalsForRole(@Param("roleId") String roleId);

}
