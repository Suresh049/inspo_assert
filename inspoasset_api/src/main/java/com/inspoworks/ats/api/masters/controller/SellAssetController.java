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
import com.inspoworks.ats.api.masters.model.SellAsset;
import com.inspoworks.ats.api.masters.service.SellAssetService;

@RestController
@CrossOrigin
public class SellAssetController implements BaseCrudController<SellAsset, String>{

	@Autowired
	private SellAssetService  service;
	
	@GetMapping("/sellAssets")
	@Override
	public Iterable<SellAsset> findAll() {
		// TODO Auto-generated method stub
		return service.findAll();
	}

	@GetMapping("/sellAssets/{id}")
	@Override
	public SellAsset findById(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.findById(id);
	}

	
	@PostMapping("/sellAssets")
	@Override
	public Result<SellAsset> create(@RequestBody SellAsset t) {
		// TODO Auto-generated method stub
		return service.create(t);
	}

	
	@PutMapping("/sellAssets")
	@Override
	public Result<SellAsset> update(@RequestBody SellAsset t) {
		// TODO Auto-generated method stub
		return service.update(t);
	}

	@DeleteMapping("/deleteSellAssets")
	@Override
	public Result<SellAsset> delete(@PathVariable String id) {
		// TODO Auto-generated method stub
		return service.delete(id);
	}

}
