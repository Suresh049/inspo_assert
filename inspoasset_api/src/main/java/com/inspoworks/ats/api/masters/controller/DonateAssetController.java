package com.inspoworks.ats.api.masters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController; 
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.DonateAsset;
import com.inspoworks.ats.api.masters.service.DonateAssetService;

@RestController
@CrossOrigin
public class DonateAssetController implements BaseCrudController<DonateAsset, String>{
	
	@Autowired
	private DonateAssetService service;

	@GetMapping("/donateAssets")
	@Override
	public Iterable<DonateAsset> findAll() {
		// TODO Auto-generated method stub
		return service.findAll();
	}

	@GetMapping("/donateAssets/{id}")
	@Override
	public DonateAsset findById(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.findById(id);
	}

	@PostMapping("/donateAssets")
	@Override
	public Result<DonateAsset> create(@RequestBody DonateAsset t) {
		// TODO Auto-generated method stub
		return service.create(t);
	}

	@PutMapping("/donateAssets")
	@Override
	public Result<DonateAsset> update(@RequestBody DonateAsset t) {
		// TODO Auto-generated method stub
		return service.update(t);
	}

	@DeleteMapping("/deleteDonateAssets/{id}")
	@Override
	public Result<DonateAsset> delete(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.delete(id);
	}

}
