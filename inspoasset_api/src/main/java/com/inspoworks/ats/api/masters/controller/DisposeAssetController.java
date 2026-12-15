package com.inspoworks.ats.api.masters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.DisposeAsset;
import com.inspoworks.ats.api.masters.service.DisposeAssetService;

@RestController
@CrossOrigin
public class DisposeAssetController implements BaseCrudController<DisposeAsset, String>{

	@Autowired
	private DisposeAssetService service;
	
	@GetMapping("/disposeAssets")
	@Override
	public Iterable<DisposeAsset> findAll() {
		// TODO Auto-generated method stub
		return service.findAll();
	}

	@GetMapping("/disposeAssets/{id}")
	@Override
	public DisposeAsset findById(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.findById(id);
	}

	@PostMapping("/disposeAssets")
	@Override
	public Result<DisposeAsset> create(@RequestBody DisposeAsset t) {
		// TODO Auto-generated method stub
		return service.create(t);
	}

	
	@PutMapping("/disposeAssets")
	@Override
	public Result<DisposeAsset> update(@RequestBody DisposeAsset t) {
		// TODO Auto-generated method stub
		return service.update(t);
	}

	
	@GetMapping("/deleteDisposeAssets/{id}")
	@Override
	public Result<DisposeAsset> delete(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.delete(id);
	}

}
