package com.inspoworks.ats.api.security.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.security.model.EmailTemplate;
import com.inspoworks.ats.api.security.service.EmailTemplateService;

@RestController
public class EmailTemplateController implements BaseCrudController<EmailTemplate, String> {

	@Autowired
	private EmailTemplateService emailTemplateService;


	@GetMapping("/emailTemplates")
	@Override
	public Iterable<EmailTemplate> findAll() {
		return emailTemplateService.findAll();
	}

	@GetMapping("/emailTemplate/{id}")
	@Override
	public EmailTemplate findById(@PathVariable String id) {
		return emailTemplateService.findById(id);
	}

	@PostMapping(value = "/emailTemplate")
	@ResponseBody
	@Override
	public Result<EmailTemplate> create(@RequestBody EmailTemplate t) {
		return emailTemplateService.create(t);
	}

	@PutMapping(value = "/emailTemplate")
	@ResponseBody
	@Override
	public Result<EmailTemplate> update(@RequestBody EmailTemplate t) {
		return emailTemplateService.update(t);
	}

	@DeleteMapping(value = "/emailTemplate/{id}")
	@Override
	public Result<EmailTemplate> delete(@PathVariable String id) {
		return emailTemplateService.delete(id);
	}

	

}
