package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.CrossOrigin;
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
import com.inspoworks.ats.api.masters.model.VendorService;
import com.inspoworks.ats.api.masters.service.VendorServiceImportResponse;
import com.inspoworks.ats.api.masters.service.VendorServiceService;
import com.inspoworks.ats.api.model.Asset;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@RestController()
@CrossOrigin
public class VendorServiceController implements BaseCrudController<VendorService, String> {

	@Autowired
	private VendorServiceService service;

	@GetMapping("/vendorServices")
	@Override
	public Iterable<VendorService> findAll() {
		return service.findAll();
	}

		@GetMapping("/vendor-services/active")
	public Result<List<VendorService>> getAllActiveServices() {
		return service.getAllActiveServices();
	}

	@GetMapping("/vendor-services/active/{assetId}")
public Result<List<VendorService>> getActiveByAssetId(@PathVariable String assetId) {
    return service.getActiveByAssetId(assetId);
}
	@GetMapping("/vendorService/{id}")
	@Override
	public VendorService findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/vendorService")
	@Override
	public Result<VendorService> create(@RequestBody VendorService t) {
		return service.create(t);
	}

	@PutMapping("/vendorService")
	@Override
	public Result<VendorService> update(@RequestBody VendorService t) {
		return service.update(t);
	}

	@DeleteMapping("/vendorService/{id}")
	public Result<VendorService> delete(@PathVariable String id) {
		return service.delete(id);
	}


	@PostMapping("/vendorService/fileReader/{sheetIndex}")
public ResponseEntity<VendorServiceImportResponse> fileReader(
        @RequestPart(name = "file", required = true) MultipartFile file,
        @PathVariable String sheetIndex) throws FileNotFoundException, IOException {

    if (!file.getOriginalFilename().endsWith(".xlsx")) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            new VendorServiceImportResponse(
                "FAILED",
                "Invalid file format. Only .xlsx files are allowed.",
                0, 0, new ArrayList<>(), new ArrayList<>()
            )
        );
    }

    return service.fileReader(file, sheetIndex);
}
	@PostMapping("/vendor-services/page")
	public Page<VendorService> vendorPagination(@RequestBody PageRequestData t) {

		return service.vendorPagination(t);
	}

		@GetMapping("/vendor-services/asset/{assetId}")
	public Result<List<VendorService>> getByAssetId(@PathVariable String assetId) {
		return service.getByAssetId(assetId);
	}

	
}
