package com.inspoworks.ats.api.masters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.Organization;
import com.inspoworks.ats.api.masters.service.OrganizationService;


@Controller
public class OrganizationController implements BaseCrudController<Organization, String>{
	
	@Autowired
	private OrganizationService service;

	@GetMapping("/organizations")
	@Override
	public Iterable<Organization> findAll() {
		return service.findAll();
	}

	@GetMapping("/organization/{id}")
	@Override
	public Organization findById(@PathVariable String id) {
		return service.findById(id);
	}
	
	
	@GetMapping("/my-organization")
	public Organization findMyOrganization() {
		return service.findMyOrganization();
	}
	

	@PostMapping("/organization")
	@Override
	public Result<Organization> create(@RequestBody Organization t) {
		return service.create(t);
	}

	@PutMapping("/organization")
	@Override
	public Result<Organization> update(@RequestBody Organization t) {
		return service.update(t);
	}

	@DeleteMapping("/organization/{id}")
	@Override
	public Result<Organization> delete(@PathVariable String id) {
		return service.delete(id);
	}
	
	@PutMapping("/update-organization")
	public Result<Organization> onboard(@RequestBody Organization t) {
		return service.onboard(t);
	}

	@GetMapping("/orgdetails")
	public Organization findOrgDetails() {
		return service.findMyOrganization();
	}
	
	
	
}
