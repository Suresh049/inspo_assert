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
import com.inspoworks.ats.api.masters.model.LegalBasis;
import com.inspoworks.ats.api.masters.service.LegalBasisService;

@RestController
public class LegalBasisController implements BaseCrudController<LegalBasis, String> {

	@Autowired
	private LegalBasisService legalBasisService;

	@GetMapping("/legalBases")
	@Override
	public Iterable<LegalBasis> findAll() {
		return legalBasisService.findAll();
	}

	@GetMapping("/legalBasis/{id}")
	@Override
	public LegalBasis findById(@PathVariable String id) {
		return legalBasisService.findById(id);
	}

	@PostMapping("/legalBasis")
	@Override
	public Result<LegalBasis> create(@RequestBody LegalBasis t) {
		return legalBasisService.create(t);
	}

	@PutMapping("/legalBasis")
	@Override
	public Result<LegalBasis> update(@RequestBody LegalBasis t) {
		return legalBasisService.update(t);
	}

	@DeleteMapping("/legalBasis/{id}")
	@Override
	public Result<LegalBasis> delete(@PathVariable String id) {
		return legalBasisService.delete(id);
	}

	@GetMapping("/legalBasis/case/{caseId}")
	public List<LegalBasis> getLegalBasisByCaseId(@PathVariable String caseId) {
		return legalBasisService.findByCaseId(caseId);
	}

	@GetMapping("/legalBasis/case/{caseId}/active")
	public List<LegalBasis> getActiveLegalBasisByCaseId(@PathVariable String caseId, @RequestParam Boolean isActive) {
		return legalBasisService.findByCaseIdAndIsActive(caseId, isActive);
	}

}
