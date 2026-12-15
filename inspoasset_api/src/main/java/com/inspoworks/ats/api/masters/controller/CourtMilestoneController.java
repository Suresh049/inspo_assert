package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.CourtMilestone;
import com.inspoworks.ats.api.masters.service.CourtMilestoneService;

@RestController
public class CourtMilestoneController implements BaseCrudController<CourtMilestone, String> {

	@Autowired
	private CourtMilestoneService courtMilestoneService;

	@GetMapping("/courtMilestones")
	@Override
	public Iterable<CourtMilestone> findAll() {
		return courtMilestoneService.findAll();
	}

	@GetMapping("/courtMilestone/{id}")
	@Override
	public CourtMilestone findById(@PathVariable String id) {
		return courtMilestoneService.findById(id);
	}

	@PostMapping("/courtMilestone")
	@Override
	public Result<CourtMilestone> create(@RequestBody CourtMilestone t) {
		return courtMilestoneService.create(t);
	}

	@PutMapping("/courtMilestone")
	@Override
	public Result<CourtMilestone> update(@RequestBody CourtMilestone t) {
		return courtMilestoneService.update(t);
	}

	@DeleteMapping("/courtMilestone/{id}")
	@Override
	public Result<CourtMilestone> delete(@PathVariable String id) {
		return courtMilestoneService.delete(id);
	}

	@GetMapping("/courtMilestone/case/{caseId}")
	public List<CourtMilestone> getMilestonesByCaseId(@PathVariable String caseId) {
		return courtMilestoneService.findByCaseId(caseId);
	}

}
