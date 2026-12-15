package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.AssetStateTransition;
import com.inspoworks.ats.api.masters.service.StateTransitionService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class StateTransitionController {

	@Autowired
	private StateTransitionService service;

	@PostMapping("/stateTransition")
	public Result<AssetStateTransition> createTransitionRule(@RequestBody AssetStateTransition transition) {
		return service.createTransitionRule(transition);
	}

	@PutMapping("/stateTransition")
	public Result<AssetStateTransition> updateTransitionRule(@RequestBody AssetStateTransition transition) {
		return service.updateTransitionRule(transition.getTransitionId(), transition);
	}

	@GetMapping("/stateTransition/org/{orgId}")
	public List<AssetStateTransition> getAllTransitionRules(@PathVariable String orgId) {
		return service.getTransitionRules(orgId, null);
	}

	@GetMapping("/stateTransition/from/{fromStateId}")
	public List<AssetStateTransition> getTransitionsFromState(@PathVariable String fromStateId) {
		return service.getTransitionRules(null, fromStateId);
	}

	@DeleteMapping("/stateTransition/{transitionId}")
	public Result<AssetStateTransition> deleteTransitionRule(@PathVariable String transitionId) {
		Result<AssetStateTransition> result = new Result<AssetStateTransition>();
		// TODO: Implement delete
		return result;
	}

}
