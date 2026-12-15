package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.ApprovalRequest;
import com.inspoworks.ats.api.masters.service.WorkflowService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1/workflow")
public class WorkflowController {

	@Autowired
	private WorkflowService workflowService;

	/**
	 * Validate if a state transition requires approval
	 * POST /rest/api/v1/workflow/validateTransition
	 * Body: { assetId: string, fromStateId: string, toStateId: string }
	 * Returns: boolean (true if transition requires approval, false if direct transition allowed)
	 */
	@PostMapping("/validateTransition")
	public Result<Boolean> validateTransition(@RequestBody ValidateTransitionRequest request) {
		Result<Boolean> result = new Result<Boolean>();
		try {
			boolean requiresApproval = workflowService.validateTransitionRequiresApproval(
					request.getAssetId(), request.getFromStateId(), request.getToStateId());
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(requiresApproval);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setData(false);
			result.setMessage("Error validating transition: " + e.getMessage());
		}
		return result;
	}

	/**
	 * Get all allowed state transitions for an asset
	 * GET /rest/api/v1/workflow/allowedTransitions/{assetId}
	 * Returns: Array of allowed state transitions for the asset
	 */
	@GetMapping("/allowedTransitions/{assetId}")
	public Result<List<String>> getAllowedTransitions(@PathVariable String assetId) {
		Result<List<String>> result = new Result<List<String>>();
		try {
			List<String> allowedTransitions = workflowService.getAllowedTransitions(assetId, null);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(allowedTransitions);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error getting allowed transitions: " + e.getMessage());
		}
		return result;
	}

	/**
	 * Create an approval request for a state transition
	 * POST /rest/api/v1/workflow/requestApproval
	 * Body: { assetId: string, toStateId: string, requestData: string (JSON) }
	 * Returns: Approval request object with requestId
	 */
	@PostMapping("/requestApproval")
	public Result<ApprovalRequest> requestApproval(@RequestBody ApprovalRequestRequest request) {
		return workflowService.createApprovalRequest(request.getAssetId(), request.getToStateId(),
				request.getRequestData());
	}

	/**
	 * Get all pending approval requests
	 * GET /rest/api/v1/workflow/pendingApprovals
	 * Returns: Array of pending approval requests
	 */
	@GetMapping("/pendingApprovals")
	public Result<List<ApprovalRequest>> getPendingApprovals() {
		Result<List<ApprovalRequest>> result = new Result<List<ApprovalRequest>>();
		try {
			List<ApprovalRequest> pendingApprovals = workflowService.getPendingApprovals(null);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(pendingApprovals);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error getting pending approvals: " + e.getMessage());
		}
		return result;
	}

	/**
	 * Approve an approval request
	 * POST /rest/api/v1/workflow/approve/{requestId}
	 * Body: { comments: string }
	 * Returns: Approval result
	 */
	@PostMapping("/approve/{requestId}")
	public Result<ApprovalRequest> approveRequest(@PathVariable String requestId,
			@RequestBody ApprovalActionRequest request) {
		return workflowService.processApproval(requestId, "APPROVE", request.getComments());
	}

	/**
	 * Reject an approval request
	 * POST /rest/api/v1/workflow/reject/{requestId}
	 * Body: { comments: string }
	 * Returns: Rejection result
	 */
	@PostMapping("/reject/{requestId}")
	public Result<ApprovalRequest> rejectRequest(@PathVariable String requestId,
			@RequestBody ApprovalActionRequest request) {
		return workflowService.processApproval(requestId, "REJECT", request.getComments());
	}

	/**
	 * Get approval history for an asset
	 * GET /rest/api/v1/workflow/approvalHistory/{assetId}
	 * Returns: Array of approval history records for the asset
	 */
	@GetMapping("/approvalHistory/{assetId}")
	public Result<List<ApprovalRequest>> getApprovalHistory(@PathVariable String assetId) {
		Result<List<ApprovalRequest>> result = new Result<List<ApprovalRequest>>();
		try {
			List<ApprovalRequest> history = workflowService.getApprovalHistory(assetId);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(history);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error getting approval history: " + e.getMessage());
		}
		return result;
	}

	// Inner classes for request bodies
	public static class ValidateTransitionRequest {
		private String assetId;
		private String fromStateId;
		private String toStateId;

		public String getAssetId() {
			return assetId;
		}

		public void setAssetId(String assetId) {
			this.assetId = assetId;
		}

		public String getFromStateId() {
			return fromStateId;
		}

		public void setFromStateId(String fromStateId) {
			this.fromStateId = fromStateId;
		}

		public String getToStateId() {
			return toStateId;
		}

		public void setToStateId(String toStateId) {
			this.toStateId = toStateId;
		}
	}

	public static class ApprovalRequestRequest {
		private String assetId;
		private String toStateId;
		private String requestData;

		public String getAssetId() {
			return assetId;
		}

		public void setAssetId(String assetId) {
			this.assetId = assetId;
		}

		public String getToStateId() {
			return toStateId;
		}

		public void setToStateId(String toStateId) {
			this.toStateId = toStateId;
		}

		public String getRequestData() {
			return requestData;
		}

		public void setRequestData(String requestData) {
			this.requestData = requestData;
		}
	}

	public static class ApprovalActionRequest {
		private String comments;

		public String getComments() {
			return comments;
		}

		public void setComments(String comments) {
			this.comments = comments;
		}
	}

}
