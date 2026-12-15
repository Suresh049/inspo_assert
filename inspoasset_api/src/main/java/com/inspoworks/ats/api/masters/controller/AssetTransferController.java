package com.inspoworks.ats.api.masters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.AssetTransfer;
import com.inspoworks.ats.api.masters.service.AssetTransferService;
import com.inspoworks.ats.api.model.Asset;


@Controller
public class AssetTransferController implements BaseCrudController<AssetTransfer, String>{
	
	@Autowired
	private AssetTransferService service;

	
	@GetMapping("/transfers")
	@Override
	public Iterable<AssetTransfer> findAll() {
		return service.findAll();
	}

	@GetMapping("/transfer/{id}")
	@Override
	public AssetTransfer findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/transfer")
	@Override
	public Result<AssetTransfer> create(@RequestBody AssetTransfer t) {
		return service.create(t);
	}

	@PutMapping("/transfer")
	@Override
	public Result<AssetTransfer> update(@RequestBody AssetTransfer t) {
		return service.update(t);
	}

	@DeleteMapping("/transfer/{id}")
	@Override
	public Result<AssetTransfer> delete(@PathVariable String id) {
		return service.delete(id);
	}

	
	@PostMapping("/transfer/page")
	public Page<AssetTransfer> assetTransferPagination(@RequestBody PageRequestData t) {

		return service.assetTransferPagination(t);
	}

}
