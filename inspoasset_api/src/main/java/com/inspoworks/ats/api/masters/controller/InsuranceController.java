package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Insurance;
import com.inspoworks.ats.api.masters.model.InsuranceAssetMapping;
import com.inspoworks.ats.api.masters.service.InsuranceService;
import com.inspoworks.ats.api.model.Asset;

@RestController
public class InsuranceController implements BaseCrudController<Insurance, String>{
	
	@Autowired
	private InsuranceService insuranceService;

	@GetMapping("/insurances")
	@Override
	public Iterable<Insurance> findAll() {
		return insuranceService.findAll();
	}

	@GetMapping("/insurance/active")
	public ResponseEntity<List<Insurance>> findActiveInsurances() {
		List<Insurance> activeInsurances = insuranceService.findActiveInsurances();
		return ResponseEntity.ok(activeInsurances);
	}

	@GetMapping("/insurance/{id}")
	@Override
	public Insurance findById(@PathVariable String id) {
		return insuranceService.findById(id);
	}

	@PostMapping("/insurance")
	@Override
	public Result<Insurance> create(@RequestBody Insurance t) {
		return insuranceService.create(t);
	}

	
	
	@PutMapping("/insurance")
	@Override
	public Result<Insurance> update(@RequestBody Insurance t) {
		return insuranceService.update(t);
	}
	
	
	
	@PutMapping("/insurance/mapping/asset")
	public Result<InsuranceAssetMapping> updateInsuranceAssets(@RequestBody InsuranceAssetMapping t) {
		return insuranceService.updateInsuranceAssets(t);
	}
	
	@PutMapping("/insurance/removing/asset")
	public Result<InsuranceAssetMapping> removeInsuranceAssets(@RequestBody List<InsuranceAssetMapping> t) {
		return insuranceService.removeInsuranceAssets(t);
	}
	

	@DeleteMapping("/insurance/{id}")
	@Override
	public Result<Insurance> delete(@PathVariable String id) {
		return insuranceService.delete(id);
	}
	
	@PostMapping("/insuranceMapping/{assetId}/{insuranceId}")
	public Result<Insurance> mapContractToAsset(@PathVariable String assetId , @PathVariable String insuranceId) {
		return  insuranceService.mapToAsset(assetId,insuranceId);
	}
	
	@DeleteMapping("/insuranceMapping/{assetId}/{insuranceId}")
public Result<String> unmapInsuranceFromAsset(
        @PathVariable String assetId,
        @PathVariable String insuranceId) {
    return insuranceService.unmapFromAsset(assetId, insuranceId);
}

	@PostMapping("/insurance-mapping")
	public Result<InsuranceAssetMapping> insuranceMapping(@RequestBody InsuranceAssetMapping t) {
		return insuranceService.insuranceMapping(t);
	}
	@GetMapping("/insuranceMapping/{insuranceId}/assets")
	public Result<List<Asset>> getAssetsByInsuranceId(@PathVariable String insuranceId) {
		return insuranceService.getAssetsByInsuranceId(insuranceId);
	}
	@GetMapping("/insuranceList/{assetId}")
	public List<Insurance> getInsuranceByAssetId(@PathVariable String assetId) {
		return insuranceService.getInsuranceByAssetId(assetId);
	}
	
	@PostMapping("/insurance/fileReader/{sheetIndex}")
	public List<Insurance> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new Insurance());
		}
			return insuranceService.fileReader(file , sheetIndex);
	}
	
	@PostMapping("/insurance/page")
	public Page<Insurance> insurancePagination(@RequestBody PageRequestData t) {

		return insuranceService.insurancePagination(t);
	}
}
