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
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.AuditQuestion;
import com.inspoworks.ats.api.masters.service.AuditQuestionService;
import com.inspoworks.ats.api.model.Asset;

@RestController
public class AuditQuestionController implements BaseCrudController<AuditQuestion, String>{
	
	@Autowired
	private AuditQuestionService questionService;

	@GetMapping("/questions")
	@Override
	public Iterable<AuditQuestion> findAll() {
		return questionService.findAll();
	}

	@GetMapping("/question/{id}")
	@Override
	public AuditQuestion findById(@PathVariable String id) {
		return questionService.findById(id);
	}

	@PostMapping("/question")
	@Override
	public Result<AuditQuestion> create(@RequestBody AuditQuestion t) {
		return questionService.create(t);
	}

	@PutMapping("/question")
	@Override
	public Result<AuditQuestion> update(@RequestBody AuditQuestion t) {
		return questionService.update(t);
	}

	@DeleteMapping("/question/{id}")
	@Override
	public Result<AuditQuestion> delete(@PathVariable String id) {
		return questionService.delete(id);
	}

	@GetMapping("/getQuestion/{category}")
	public List<AuditQuestion> findByCategoryId(@PathVariable String category) {
		return questionService.findByCategoryId(category);
	}
	@PostMapping("/questions/page")
	public Page<AuditQuestion> getQuestionPagination(@RequestBody PageRequestData t) {

		return questionService.getQuestionPagination(t);
	}
}
