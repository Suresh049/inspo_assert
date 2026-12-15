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
import com.inspoworks.ats.api.masters.model.LostAsset;
import com.inspoworks.ats.api.masters.service.LostAssetService;

@RestController
@CrossOrigin
public class LostAssetController implements BaseCrudController<LostAsset, String>{

	@Autowired
	private LostAssetService service;
	
	
	@GetMapping("/lostAssets")
	@Override
	public Iterable<LostAsset> findAll() {
		// TODO Auto-generated method stub
		return service.findAll();
	}

	@GetMapping("/lostAssets/{id}")
	@Override
	public LostAsset findById(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.findById(id);
	}

	@PostMapping("/lostAssets")
	@Override
	public Result<LostAsset> create(@RequestBody LostAsset t) {
		// TODO Auto-generated method stub
		return service.create(t);
	}

	@PutMapping("/lostAssets")
	@Override
	public Result<LostAsset> update(@RequestBody LostAsset t) {
		// TODO Auto-generated method stub
		return service.update(t);
	}

	@DeleteMapping("/deleteLostAssets/{id}")
	@Override
	public Result<LostAsset> delete(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.delete(id);
	}

}
