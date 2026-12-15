package com.inspoworks.ats.api.masters.service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.AssetStateTransition;
import com.inspoworks.ats.api.masters.repository.AssetStateTransitionRepository;

@Service
public class StateTransitionService implements BaseService<AssetStateTransition, String> {

	@Autowired
	private AssetStateTransitionRepository repository;

	@Override
	public List<AssetStateTransition> findAll() {
		return repository.findAll();
	}

	@Override
	public AssetStateTransition findById(String id) {
		return repository.findById(id).orElse(null);
	}

	@Override
	public Result<AssetStateTransition> create(AssetStateTransition transition) {
		return createTransitionRule(transition);
	}

	@Override
	public Result<AssetStateTransition> update(AssetStateTransition transition) {
		return updateTransitionRule(transition.getTransitionId(), transition);
	}

	@Override
	public Result<AssetStateTransition> delete(String id) {
		Result<AssetStateTransition> result = new Result<AssetStateTransition>();
		try {
			AssetStateTransition transition = repository.findById(id).orElse(null);
			if (transition != null) {
				repository.deleteById(id);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.SUCCESS_MESSAGE);
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Transition rule not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error deleting transition rule: " + e.getMessage());
		}
		return result;
	}

	/**
	 * Create a new state transition rule
	 * 
	 * @param transition The transition rule to create
	 * @return Result containing the created transition rule
	 */
	public Result<AssetStateTransition> createTransitionRule(AssetStateTransition transition) {
		Result<AssetStateTransition> result = new Result<AssetStateTransition>();

		try {
			// Validate required fields
			if (transition.getToStateId() == null || transition.getToStateId().trim().isEmpty()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("To state ID is required");
				return result;
			}

			if (transition.getOrgId() == null || transition.getOrgId().trim().isEmpty()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Organization ID is required");
				return result;
			}

			// Set defaults
			if (transition.getIsActive() == null) {
				transition.setIsActive(true);
			}
			if (transition.getRequiresApproval() == null) {
				transition.setRequiresApproval(false);
			}
			if (transition.getPriority() == null) {
				transition.setPriority(0);
			}

			// Generate ID if not provided
			if (transition.getTransitionId() == null || transition.getTransitionId().trim().isEmpty()) {
				transition.setTransitionId(CommonUtil.getID());
			}

			// Set created date
			CommonUtil.setCreatedOn(transition);

			repository.save(transition);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(transition);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error creating transition rule: " + e.getMessage());
		}

		return result;
	}

	/**
	 * Update an existing state transition rule
	 * 
	 * @param transitionId The ID of the transition rule to update
	 * @param transition   The updated transition rule data
	 * @return Result containing the updated transition rule
	 */
	public Result<AssetStateTransition> updateTransitionRule(String transitionId, AssetStateTransition transition) {
		Result<AssetStateTransition> result = new Result<AssetStateTransition>();

		try {
			AssetStateTransition existing = repository.findById(transitionId).orElse(null);
			if (existing == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Transition rule not found");
				return result;
			}

			// Validate required fields
			if (transition.getToStateId() != null && transition.getToStateId().trim().isEmpty()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("To state ID cannot be empty");
				return result;
			}

			// Update fields
			if (transition.getFromStateId() != null) {
				existing.setFromStateId(transition.getFromStateId());
			}
			if (transition.getToStateId() != null) {
				existing.setToStateId(transition.getToStateId());
			}
			if (transition.getOrgId() != null) {
				existing.setOrgId(transition.getOrgId());
			}
			if (transition.getRequiresApproval() != null) {
				existing.setRequiresApproval(transition.getRequiresApproval());
			}
			if (transition.getApprovalWorkflowId() != null) {
				existing.setApprovalWorkflowId(transition.getApprovalWorkflowId());
			}
			if (transition.getIsActive() != null) {
				existing.setIsActive(transition.getIsActive());
			}
			if (transition.getPriority() != null) {
				existing.setPriority(transition.getPriority());
			}
			if (transition.getConditions() != null) {
				existing.setConditions(transition.getConditions());
			}
			if (transition.getNotes() != null) {
				existing.setNotes(transition.getNotes());
			}

			// Update modified date
			CommonUtil.setModifiedOn(existing);

			repository.save(existing);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(existing);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating transition rule: " + e.getMessage());
		}

		return result;
	}

	/**
	 * Get transition rules filtered by organization ID and/or from state ID
	 * 
	 * @param orgId       Organization ID (can be null)
	 * @param fromStateId From state ID (can be null)
	 * @return List of matching transition rules
	 */
	public List<AssetStateTransition> getTransitionRules(String orgId, String fromStateId) {
		List<AssetStateTransition> rules = new ArrayList<>();

		try {
			if ( fromStateId != null && !fromStateId.trim().isEmpty()) {
				// Filter by both orgId and fromStateId
				List<AssetStateTransition> allOrgRules = repository.findAll();
				rules = allOrgRules.stream()
						.filter(rule -> fromStateId.equals(rule.getFromStateId()) || rule.getFromStateId() == null)
						.collect(Collectors.toList());
			} else if (orgId != null && !orgId.trim().isEmpty()) {
				// Filter by orgId only
				rules = repository.findAll();
			} else if (fromStateId != null && !fromStateId.trim().isEmpty()) {
				// Filter by fromStateId only
				rules = repository.findByFromStateId(fromStateId);
			} else {
				// No filters - return all
				rules = repository.findAll();
			}

			// Filter to only active rules
			rules = rules.stream()
					.filter(rule -> rule.getIsActive() == null || rule.getIsActive())
					.collect(Collectors.toList());
		} catch (Exception e) {
			// Log error and return empty list
			System.err.println("Error getting transition rules: " + e.getMessage());
		}

		return rules;
	}

	/**
	 * Get all active transition rules for an organization
	 * 
	 * @param orgId Organization ID
	 * @return List of active transition rules
	 */
	public List<AssetStateTransition> getActiveTransitionRules(String orgId) {
		return repository.findByIsActive(true);
	}

	/**
	 * Check if a transition from one state to another is allowed
	 * 
	 * @param orgId      Organization ID
	 * @param fromStateId From state ID (can be null)
	 * @param toStateId   To state ID
	 * @return true if transition is allowed, false otherwise
	 */
	public boolean isTransitionAllowed(String orgId, String fromStateId, String toStateId) {
		List<AssetStateTransition> rules = getActiveTransitionRules(orgId);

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

}
