package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.Judgment;
import com.inspoworks.ats.api.masters.service.JudgmentService;

@RestController
public class JudgmentController implements BaseCrudController<Judgment, String> {

	@Autowired
	private JudgmentService judgmentService;

	@GetMapping("/judgments")
	@Override
	public Iterable<Judgment> findAll() {
		return judgmentService.findAll();
	}

	@GetMapping("/judgment/{id}")
	@Override
	public Judgment findById(@PathVariable String id) {
		return judgmentService.findById(id);
	}

	@PostMapping("/judgment")
	@Override
	public Result<Judgment> create(@RequestBody Judgment t) {
		return judgmentService.create(t);
	}

	@PutMapping("/judgment")
	@Override
	public Result<Judgment> update(@RequestBody Judgment t) {
		return judgmentService.update(t);
	}

	@DeleteMapping("/judgment/{id}")
	@Override
	public Result<Judgment> delete(@PathVariable String id) {
		return judgmentService.delete(id);
	}

	@GetMapping("/judgment/case/{caseId}")
	public List<Judgment> getJudgmentsByCaseId(@PathVariable String caseId) {
		return judgmentService.findByCaseId(caseId);
	}

	@GetMapping("/judgment/case/{caseId}/final")
	public List<Judgment> getFinalJudgmentsByCaseId(@PathVariable String caseId, @RequestParam Boolean isFinal) {
		return judgmentService.findByCaseIdAndIsFinal(caseId, isFinal);
	}

}
