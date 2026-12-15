package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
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
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.SpareData;
import com.inspoworks.ats.api.masters.model.Spare;
import com.inspoworks.ats.api.masters.service.SpareImportResponse;
import com.inspoworks.ats.api.masters.service.SpareService;
import com.inspoworks.ats.api.model.Asset;
import java.util.Map;
import org.springframework.http.HttpStatus;

 
@RestController
public class SpareContoller implements BaseCrudController<Spare , String>{

	@Autowired(required = true)
	private SpareService spareService;
	
	@GetMapping("/spareList")
	@Override
	public Iterable<Spare> findAll() { 
		return spareService.findAll();
	}

	@GetMapping("/spareList/active")
	public List<Spare> findAllActive() {
		return spareService.findAllActive();
	}
		@GetMapping("/spareMapping/{assetId}")
	public List<Spare> getSparesByAsset(@PathVariable String assetId) {
		return spareService.getSparesByAssetId(assetId);
	}
	@GetMapping("/spare-detail/{id}")
	@Override
	public Spare findById( @PathVariable String id) {
		return spareService.findById(id);
	}

	@PostMapping("/spare")
	@Override
	@ResponseBody
	public Result<Spare> create(@RequestBody Spare t) {  
		return spareService.create(t);
	}

	@PutMapping("/spare")
	@Override
	@ResponseBody
	public Result<Spare> update(@RequestBody Spare t) {
		 return spareService.update(t);
	}

	@DeleteMapping("/spare/{id}")
	@Override
	public Result<Spare> delete(@PathVariable  String id) { 
		return spareService.delete(id);
	}
	
	// @PostMapping("/spareMapping/{assetId}/{spareId}")
	// public Result<Spare> mapContractToAsset(@PathVariable String assetId , @PathVariable String spareId) {
	// 	return  spareService.mapToAsset(assetId,spareId);
	// }
	@PostMapping("/spareMapping/{assetId}/{spareId}")
	public Result<Spare> mapContractToAsset(
		@PathVariable String assetId,
		@PathVariable String spareId,
		@RequestBody Map<String, String> body 
	) {
		String partQuantity = body.get("partQuantity"); 
		return spareService.mapToAsset(assetId, spareId, partQuantity);
	}
	
	@DeleteMapping("/spareMapping/{assetId}/{spareId}")
	public Result<Spare> unmapSpareFromAsset(
			@PathVariable String assetId,
			@PathVariable String spareId,
			@RequestParam(defaultValue = "RETURN_TO_STOCK") String reason) {
		return spareService.unmapFromAsset(assetId, spareId, reason);
	}
	
	@PostMapping("/spare/fileReader/{sheetIndex}")
public ResponseEntity<SpareImportResponse> fileReader(
        @RequestPart(name = "file", required = true) MultipartFile file,
        @PathVariable String sheetIndex) throws FileNotFoundException, IOException {

    if (!file.getOriginalFilename().endsWith(".xlsx")) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            new SpareImportResponse(
                "FAILED",
                "Invalid file format. Only .xlsx files are allowed.",
                0, 0, new ArrayList<>(), new ArrayList<>()
            )
        );
    }

    return spareService.fileReader(file, sheetIndex);
}
	@PostMapping("/spare/page")
	public Page<Spare> sparePagination(@RequestBody PageRequestData t) {

		return spareService.sparePagination(t);
	}
	
	@GetMapping("/asset/spare/{assetId}")
	public List<SpareData> getAssetWiseSpare(@PathVariable String assetId) {
		return spareService.getAssetWiseSpare(assetId);
	}
	
	@GetMapping("/spare/sync")
	public Result<Spare> getSyncSpare() {
		return spareService.getSyncSpare();
	}
}
