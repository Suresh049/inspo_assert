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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.VendorServiceType;
import com.inspoworks.ats.api.masters.service.VendorServiceTypeService;
import com.inspoworks.ats.api.model.Asset;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
@RestController
public class VendorServiceTypeController implements BaseCrudController<VendorServiceType, String>{

	@Autowired
	private VendorServiceTypeService service;
	
	@GetMapping("/serviceTypes")
	@Override
	public Iterable<VendorServiceType> findAll() {
		return service.findAll();
	}

	@GetMapping("/serviceType/{id}")
	@Override
	public VendorServiceType findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/serviceType")
	@Override
	public Result<VendorServiceType> create(@RequestBody VendorServiceType t) {
		return service.create(t);
	}

	@PutMapping("/serviceType")
	@Override
	public Result<VendorServiceType> update(@RequestBody VendorServiceType t) {
		return service.update(t);
	}

	@DeleteMapping("/serviceType/{id}")
	@Override
	public Result<VendorServiceType> delete(@PathVariable String id) {
		return service.delete(id);
	}
	
	@PostMapping("/serviceType/fileReader/{sheetIndex}")
	public List<VendorServiceType> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new VendorServiceType());
		}
			return service.fileReader(file , sheetIndex);
	}
	@PostMapping("/service-type/page")
	public Page<VendorServiceType> serviceTypePagination(@RequestBody PageRequestData t) {

		return service.serviceTypePagination(t);
	}

	@PostMapping("/serviceTypeMapping/{assetId}/{serviceTypeId}")
public Result<VendorServiceType> mapServiceTypeToAsset(
        @PathVariable String assetId,
        @PathVariable String serviceTypeId) {
    return service.mapToAsset(assetId, serviceTypeId);
}

@DeleteMapping("/serviceTypeMapping/{assetId}/{serviceTypeId}")
public Result<VendorServiceType> unmapServiceTypeFromAsset(
        @PathVariable String assetId,
        @PathVariable String serviceTypeId) {
    return service.unmapFromAsset(assetId, serviceTypeId);
}
}
