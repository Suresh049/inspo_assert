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
import com.inspoworks.ats.api.masters.model.AssetCustodyTransfer;
import com.inspoworks.ats.api.masters.service.AssetCustodyTransferService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class AssetCustodyTransferController implements BaseCrudController<AssetCustodyTransfer, String> {

	@Autowired
	private AssetCustodyTransferService service;

	@GetMapping("/assetCustodyTransfer")
	@Override
	public Iterable<AssetCustodyTransfer> findAll() {
		return service.findAll();
	}

	@GetMapping("/assetCustodyTransfer/{id}")
	@Override
	public AssetCustodyTransfer findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/assetCustodyTransfer")
	@Override
	public Result<AssetCustodyTransfer> create(@RequestBody AssetCustodyTransfer transfer) {
		return service.create(transfer);
	}

	@PutMapping("/assetCustodyTransfer")
	@Override
	public Result<AssetCustodyTransfer> update(@RequestBody AssetCustodyTransfer transfer) {
		return service.update(transfer);
	}

	@DeleteMapping("/assetCustodyTransfer/{transferId}")
	@Override
	public Result<AssetCustodyTransfer> delete(@PathVariable("transferId") String id) {
		return service.delete(id);
	}

	@GetMapping("/assetCustodyTransfer/asset/{assetId}")
	public List<AssetCustodyTransfer> getCustodyHistory(@PathVariable String assetId) {
		return service.getCustodyHistory(assetId);
	}

	@GetMapping("/assetCustodyTransfer/asset/{assetId}/current")
	public AssetCustodyTransfer getCurrentCustodian(@PathVariable String assetId) {
		return service.getCurrentCustodian(assetId);
	}

	@GetMapping("/assetCustodyTransfer/asset/{assetId}/chain")
	public List<AssetCustodyTransfer> getCustodyChain(@PathVariable String assetId) {
		return service.getCustodyChain(assetId);
	}

}
