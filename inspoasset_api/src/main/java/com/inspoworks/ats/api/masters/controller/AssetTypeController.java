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
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.dto.AssetTypeCountDTO;
import com.inspoworks.ats.api.masters.dto.AssetTypeCountResponse;
import com.inspoworks.ats.api.masters.model.AssetType;
import com.inspoworks.ats.api.masters.service.AssetTypeService;
import com.inspoworks.ats.api.model.Asset;


@Controller
public class AssetTypeController implements BaseCrudController<AssetType, String>{
	
	@Autowired
	private AssetTypeService assetTypeService;

	@GetMapping("/assettypes")
	@Override
	public Iterable<AssetType> findAll() {
		return assetTypeService.findAll();
	}

	@GetMapping("/assettype/{id}")
	@Override
	public AssetType findById(@PathVariable String id) {
		return assetTypeService.findById(id);
	}

	@PostMapping("/assettype")
	@Override
	public Result<AssetType> create(@RequestBody AssetType t) {
		return assetTypeService.create(t);
	}

	@PutMapping("/assettype")
	@Override
	public Result<AssetType> update(@RequestBody AssetType t) {
		return assetTypeService.update(t);
	}

	@DeleteMapping("/assettype/{id}")
	@Override
	public Result<AssetType> delete(@PathVariable String id) {
		return assetTypeService.delete(id);
	}
	
	@PostMapping("/assetType/fileReader/{sheetIndex}")
	public List<AssetType> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new AssetType());
		}
			return assetTypeService.fileReader(file , sheetIndex);
	}
	@PostMapping("/asset-type/page")
	public Page<AssetType> assetTypePagination(@RequestBody PageRequestData t) {

		return assetTypeService.assetTypePagination(t);
	}

	@PostMapping("/asset-type/page-with-count")
	public AssetTypeCountResponse assetTypePaginationWithCount(@RequestBody(required = false) PageRequestData t) {
		return assetTypeService.assetTypePaginationWithCount(t);
	}
}
