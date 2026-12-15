package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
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
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Case;
import com.inspoworks.ats.api.masters.service.CaseService;
import com.inspoworks.ats.api.model.Asset;

@RestController
public class CaseController implements BaseCrudController<Case, String> {

	@Autowired
	private CaseService caseService;

	@GetMapping("/cases")
	@Override
	public Iterable<Case> findAll() {
		return caseService.findAll();
	}

	@GetMapping("/case/{id}")
	@Override
	public Case findById(@PathVariable String id) {
		return caseService.findById(id);
	}

	@PostMapping("/case")
	@Override
	public Result<Case> create(@RequestBody Case t) {
		return caseService.create(t);
	}

	@PutMapping("/case")
	@Override
	public Result<Case> update(@RequestBody Case t) {
		return caseService.update(t);
	}

	@DeleteMapping("/case/{id}")
	@Override
	public Result<Case> delete(@PathVariable String id) {
		return caseService.delete(id);
	}

	@GetMapping("/cases/type")
	public List<Case> findByCaseType(@RequestParam String caseType) {
		return caseService.findByCaseType(caseType);
	}

	@GetMapping("/cases/status")
	public List<Case> findByStatus(@RequestParam String status) {
		return caseService.findByStatus(status);
	}

	@GetMapping("/cases/filter")
	public List<Case> findByCaseTypeAndStatus(@RequestParam String caseType, @RequestParam String status) {
		return caseService.findByCaseTypeAndStatus(caseType, status);
	}
	
	@PostMapping("/cases/page")
	public Page<Case> casesPagination(@RequestBody PageRequestData t) {

		return caseService.casesPagination(t);
	}

}
