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
import com.inspoworks.ats.api.masters.model.BrokenAsset;
import com.inspoworks.ats.api.masters.service.BrokenAssetService;

@RestController
@CrossOrigin
public class BrokenAssetController implements BaseCrudController<BrokenAsset, String>{

	@Autowired
	private BrokenAssetService service;
	
	@GetMapping("/brokenAssets")
	@Override
	public Iterable<BrokenAsset> findAll() {
		// TODO Auto-generated method stub
		return service.findAll();
	}

	@GetMapping("/brokenAssets/{id}")
	@Override
	public BrokenAsset findById(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.findById(id);
	}

	@PostMapping("/brokenAssets")
	@Override
	public Result<BrokenAsset> create(@RequestBody BrokenAsset t) {
		// TODO Auto-generated method stub
		return service.create(t);
	}

	@PutMapping("/brokenAssets")
	@Override
	public Result<BrokenAsset> update(@RequestBody BrokenAsset t) {
		// TODO Auto-generated method stub
		return service.update(t);
	}

	@DeleteMapping("/deleteBrokenAssets/{id}")
	@Override
	public Result<BrokenAsset> delete(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.delete(id);
	}

}
