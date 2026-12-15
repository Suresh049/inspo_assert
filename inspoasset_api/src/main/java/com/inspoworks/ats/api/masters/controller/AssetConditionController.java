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
import com.inspoworks.ats.api.masters.model.AssetCondition;
import com.inspoworks.ats.api.masters.service.AssetConditionService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class AssetConditionController implements BaseCrudController<AssetCondition, String> {

	@Autowired
	private AssetConditionService service;

	@GetMapping("/assetCondition")
	@Override
	public Iterable<AssetCondition> findAll() {
		return service.findAll();
	}

	@GetMapping("/assetCondition/{id}")
	@Override
	public AssetCondition findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/assetCondition")
	@Override
	public Result<AssetCondition> create(@RequestBody AssetCondition condition) {
		return service.create(condition);
	}

	@PutMapping("/assetCondition")
	@Override
	public Result<AssetCondition> update(@RequestBody AssetCondition condition) {
		return service.update(condition);
	}

	@DeleteMapping("/assetCondition/{conditionId}")
	@Override
	public Result<AssetCondition> delete(@PathVariable("conditionId") String id) {
		return service.delete(id);
	}

	@GetMapping("/assetCondition/asset/{assetId}")
	public List<AssetCondition> getAssetConditions(@PathVariable String assetId) {
		return service.getConditionHistory(assetId);
	}

	@GetMapping("/assetCondition/asset/{assetId}/current")
	public AssetCondition getCurrentCondition(@PathVariable String assetId) {
		return service.getCurrentCondition(assetId);
	}

}
