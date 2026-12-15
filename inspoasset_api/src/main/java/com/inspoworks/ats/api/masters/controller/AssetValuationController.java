package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.AssetValuation;
import com.inspoworks.ats.api.masters.service.AssetValuationService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class AssetValuationController implements BaseCrudController<AssetValuation, String> {

	@Autowired
	private AssetValuationService service;

	@GetMapping("/assetValuation")
	@Override
	public Iterable<AssetValuation> findAll() {
		return service.findAll();
	}

	@GetMapping("/assetValuation/{id}")
	@Override
	public AssetValuation findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/assetValuation")
	@Override
	public Result<AssetValuation> create(@RequestBody AssetValuation valuation) {
		return service.create(valuation);
	}

	@PutMapping("/assetValuation")
	@Override
	public Result<AssetValuation> update(@RequestBody AssetValuation valuation) {
		return service.update(valuation);
	}

	@DeleteMapping("/assetValuation/{valuationId}")
	@Override
	public Result<AssetValuation> delete(@PathVariable("valuationId") String id) {
		return service.delete(id);
	}

	@GetMapping("/assetValuation/asset/{assetId}")
	public List<AssetValuation> getAssetValuations(@PathVariable String assetId) {
		return service.getValuationHistory(assetId);
	}

	@GetMapping("/assetValuation/asset/{assetId}/current")
	public AssetValuation getCurrentValuation(@PathVariable String assetId) {
		return service.getCurrentValuation(assetId);
	}

	@GetMapping("/assetValuation/asset/{assetId}/type/{type}")
	public List<AssetValuation> getValuationByType(@PathVariable String assetId, @PathVariable String type) {
		return service.getValuationByType(assetId, type);
	}

}
