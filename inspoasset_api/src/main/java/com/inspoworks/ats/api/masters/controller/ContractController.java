package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.ContractDetail;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Contract;
import com.inspoworks.ats.api.masters.service.ContractService;
import com.inspoworks.ats.api.model.Asset;


@Controller
public class ContractController implements BaseCrudController<Contract, String>{
	
	@Autowired
	private ContractService contractService;

	@GetMapping("/contracts")
	@Override
	public Iterable<Contract> findAll() {
		return contractService.findAll();
	}
	
	@GetMapping("/contract-detail/{id}")
	public ContractDetail getContractDetail(@PathVariable String id) {
		return contractService.getContractDetail(id);
	}
	
	@PostMapping("/contractMapping/{assetId}/{contractId}")
	public Result<Contract> mapContractToAsset(@PathVariable String assetId , @PathVariable String contractId) {
		return  contractService.mapToAsset(assetId,contractId);
	}
	
	@DeleteMapping("/contractMapping/{assetId}/{contractId}")
	public Result<Contract> unmapContractFromAsset(@PathVariable String assetId, @PathVariable String contractId) {
		return contractService.unmapFromAsset(assetId, contractId);
	}
	@GetMapping("/contractMapping/{contractId}/assets")
	public Result<List<Asset>> getAssetsByContractId(@PathVariable String contractId) {
		return contractService.getAssetsByContractId(contractId);
	}
	@GetMapping("/contract/{id}")
	@Override
	public Contract findById(@PathVariable String id) {
		return contractService.findById(id);
	}

	@PostMapping("/contract")
	@Override
	public Result<Contract> create(@RequestBody Contract t) {
		return contractService.create(t);
	}

	@PutMapping("/contract")
	@Override
	public Result<Contract> update(@RequestBody Contract t) {
		return contractService.update(t);
	}

	@DeleteMapping("/contract/{id}")
	@Override
	public Result<Contract> delete(@PathVariable String id) {
		return contractService.delete(id);
	}

	@GetMapping("/contract-list/{assetId}")
	public Contract findByAssetId(@PathVariable String assetId) {
		return contractService.findByAssetId(assetId);
	}
	
	@PostMapping("/contract/fileReader/{sheetIndex}")
	public List<Contract> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new Contract());
		}
			return contractService.fileReader(file , sheetIndex);
	}
	
	@PostMapping("/contract/page")
	public Page<Contract> contractPagination(@RequestBody PageRequestData t) {

		return contractService.contractPagination(t);
	}
}
