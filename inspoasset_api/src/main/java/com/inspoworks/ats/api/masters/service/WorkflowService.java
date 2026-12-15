package com.inspoworks.ats.api.masters.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.ApprovalAction;
import com.inspoworks.ats.api.masters.model.ApprovalRequest;
import com.inspoworks.ats.api.masters.model.ApprovalStep;
import com.inspoworks.ats.api.masters.model.AssetStateTransition;
import com.inspoworks.ats.api.masters.repository.ApprovalActionRepository;
import com.inspoworks.ats.api.masters.repository.ApprovalRequestRepository;
import com.inspoworks.ats.api.masters.repository.ApprovalStepRepository;
import com.inspoworks.ats.api.masters.repository.AssetStateTransitionRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;

@Service
public class WorkflowService {

	@Autowired
	private AssetStateTransitionRepository transitionRepository;

	@Autowired
	private ApprovalRequestRepository requestRepository;

	@Autowired
	private ApprovalStepRepository stepRepository;

	@Autowired
	private ApprovalActionRepository actionRepository;

	@Autowired
	private AssetRepository assetRepository;

	@Autowired
	private StateTransitionService transitionService;

	public boolean validateStateTransition(String assetId, String fromStateId, String toStateId) {
		Asset asset = assetRepository.findById(assetId).orElse(null);
		if (asset == null) {
			return false;
		}


		// Get all active transition rules for this org
		List<AssetStateTransition> rules = transitionRepository.findByIsActive(true);

		// Check if transition is allowed
		for (AssetStateTransition rule : rules) {
			// Check if fromState matches (null means any state)
			if (rule.getFromStateId() == null || rule.getFromStateId().equals(fromStateId)) {
				// Check if toState matches
				if (rule.getToStateId().equals(toStateId)) {
					return true; // Transition is allowed
				}
			}
		}

		return false; // No matching rule found
	}

	/**
	 * Validate if a state transition requires approval
	 * 
	 * @param assetId    Asset ID
	 * @param fromStateId From state ID (can be null)
	 * @param toStateId   To state ID
	 * @return true if transition requires approval, false if direct transition allowed
	 */
	public boolean validateTransitionRequiresApproval(String assetId, String fromStateId, String toStateId) {
		Asset asset = assetRepository.findById(assetId).orElse(null);
		if (asset == null) {
			return false; // Asset not found - allow direct transition
		}



		// Get all active transition rules for this org
		List<AssetStateTransition> rules = transitionRepository.findByIsActive(true);

		// Find matching rule
		for (AssetStateTransition rule : rules) {
			// Check if fromState matches (null means any state)
			if (rule.getFromStateId() == null || rule.getFromStateId().equals(fromStateId)) {
				// Check if toState matches
				if (rule.getToStateId().equals(toStateId)) {
					// Found matching rule - return whether it requires approval
					return rule.getRequiresApproval() != null && rule.getRequiresApproval();
				}
			}
		}

		// No matching rule found - allow direct transition (no approval required)
		return false;
	}

	public List<String> getAllowedTransitions(String assetId, String currentStateId) {
		Asset asset = assetRepository.findById(assetId).orElse(null);
		if (asset == null) {
			return new ArrayList<>();
		}

		
		// If currentStateId is null, get it from asset
		if (currentStateId == null) {
			//currentStateId = asset.getAssetState();
		}

		// Get all active transition rules
		List<AssetStateTransition> rules = transitionRepository.findByIsActive(true);

		// Filter rules that match current state (or allow any state)
		return rules.stream()
				.filter(rule -> rule.getFromStateId() == null || rule.getFromStateId().equals(currentStateId))
				.map(AssetStateTransition::getToStateId)
				.distinct()
				.collect(Collectors.toList());
	}

	public Result<ApprovalRequest> createApprovalRequest(String assetId, String toStateId, String requestData) {
		Result<ApprovalRequest> result = new Result<ApprovalRequest>();

		try {
			Asset asset = assetRepository.findById(assetId).orElse(null);
			if (asset == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Asset not found");
				return result;
			}

			String currentStateId = asset.getAssetState();
			List<AssetStateTransition> rules = transitionRepository.findByIsActive(true);
			AssetStateTransition matchingRule = null;

			for (AssetStateTransition rule : rules) {
				if ((rule.getFromStateId() == null || rule.getFromStateId().equals(currentStateId))
						&& rule.getToStateId().equals(toStateId)) {
					matchingRule = rule;
					break;
				}
			}

			if (matchingRule == null || matchingRule.getRequiresApproval() == null || !matchingRule.getRequiresApproval()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Approval not required for this transition");
				return result;
			}

			// Create approval request
			ApprovalRequest request = new ApprovalRequest();
			request.setRequestId(CommonUtil.getID());
			request.setAssetId(assetId);
			request.setWorkflowId(matchingRule.getApprovalWorkflowId());
			request.setRequestedBy(getCurrentUserId());
			request.setRequestType("STATE_CHANGE");
			request.setFromState(currentStateId);
			request.setToState(toStateId);
			request.setRequestData(requestData);
			request.setStatus("PENDING");
			request.setCurrentStepOrder(1); // Start with first step
			request.setRequestedDate(new Date());

			requestRepository.save(request);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(request);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error creating approval request: " + e.getMessage());
		}

		return result;
	}

	public Result<ApprovalRequest> processApproval(String requestId, String action, String comments) {
		Result<ApprovalRequest> result = new Result<ApprovalRequest>();

		try {
			ApprovalRequest request = requestRepository.findById(requestId).orElse(null);
			if (request == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Approval request not found");
				return result;
			}

			// Get current step
			List<ApprovalStep> steps = stepRepository.findByWorkflowIdOrderByStepOrder(request.getWorkflowId());
			if (steps.isEmpty() || request.getCurrentStepOrder() > steps.size()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Invalid workflow step");
				return result;
			}

			ApprovalStep currentStep = steps.get(request.getCurrentStepOrder() - 1);

			// Create approval action
			ApprovalAction approvalAction = new ApprovalAction();
			approvalAction.setActionId(CommonUtil.getID());
			approvalAction.setRequestId(requestId);
			approvalAction.setStepId(currentStep.getStepId());
			approvalAction.setActionBy(getCurrentUserId());
			approvalAction.setAction(action);
			approvalAction.setActionDate(new Date());
			approvalAction.setComments(comments);
			actionRepository.save(approvalAction);

			if ("APPROVE".equals(action)) {
				// Check if this is the last step
				if (request.getCurrentStepOrder() >= steps.size()) {
					// All steps approved - complete the request
					request.setStatus("APPROVED");
					request.setCompletedDate(new Date());

					// Update asset state
					Asset asset = assetRepository.findById(request.getAssetId()).orElse(null);
					if (asset != null) {
						asset.setAssetState(request.getToState());
						assetRepository.save(asset);
					}
				} else {
					// Move to next step
					request.setCurrentStepOrder(request.getCurrentStepOrder() + 1);
				}
			} else if ("REJECT".equals(action)) {
				request.setStatus("REJECTED");
				request.setCompletedDate(new Date());
			}

			requestRepository.save(request);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(request);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error processing approval: " + e.getMessage());
		}

		return result;
	}

	public List<ApprovalRequest> getPendingApprovals(String userId) {
		// Get all pending approvals (if userId is null, return all pending)
		if (userId == null || userId.trim().isEmpty()) {
			return requestRepository.findByStatus("PENDING");
		}
		// Get approvals pending for user (by user ID or role)
		List<ApprovalRequest> userApprovals = requestRepository.findPendingApprovalsForUser(userId);
		// TODO: Also get approvals by role
		return userApprovals;
	}

	public List<ApprovalRequest> getApprovalHistory(String assetId) {
		return requestRepository.findByAssetIdOrderByRequestedDateDesc(assetId);
	}

	private String getCurrentUserId() {
		// TODO: Get current user from security context
		return "SYSTEM";
	}

}
