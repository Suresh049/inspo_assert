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
import com.inspoworks.ats.api.masters.model.RepairAsset;
import com.inspoworks.ats.api.masters.service.RepairAssetService;

@RestController
@CrossOrigin
public class RepairAssetController implements BaseCrudController<RepairAsset, String>{

	@Autowired
	private RepairAssetService service;
	
	
	@GetMapping("/repairAssets")
	@Override
	public Iterable<RepairAsset> findAll() {
		// TODO Auto-generated method stub
		return service.findAll();
	}

	@GetMapping("/repairAssets/{id}")
	@Override
	public RepairAsset findById(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.findById(id);
	}

	@PostMapping("/repairAssets")
	@Override
	public Result<RepairAsset> create(@RequestBody RepairAsset t) {
		// TODO Auto-generated method stub
		return service.create(t);
	}

	@PutMapping("/repairAssets")
	@Override
	public Result<RepairAsset> update(@RequestBody RepairAsset t) {
		// TODO Auto-generated method stub
		return service.update(t);
	}

	@DeleteMapping("/deleteRepairAssets/{id}")
	@Override
	public Result<RepairAsset> delete(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.delete(id);
	}

}
