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
import com.inspoworks.ats.api.security.model.FAQ;
import com.inspoworks.ats.api.security.service.FAQService;

@RestController
public class FAQController implements BaseCrudController<FAQ, String> {

	@Autowired
	private FAQService faqService;


	@GetMapping("/faqs")
	@Override
	public Iterable<FAQ> findAll() {
		return faqService.findAll();
	}

	@GetMapping("/faq/{id}")
	@Override
	public FAQ findById(@PathVariable String id) {
		return faqService.findById(id);
	}

	@PostMapping(value = "/faq")
	@ResponseBody
	@Override
	public Result<FAQ> create(@RequestBody FAQ t) {
		return faqService.create(t);
	}

	@PutMapping(value = "/faq")
	@ResponseBody
	@Override
	public Result<FAQ> update(@RequestBody FAQ t) {
		return faqService.update(t);
	}

	@DeleteMapping(value = "/faq/{id}")
	@Override
	public Result<FAQ> delete(@PathVariable String id) {
		return faqService.delete(id);
	}

	

}
