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
import com.inspoworks.ats.api.masters.model.AssetState;
import com.inspoworks.ats.api.masters.service.AssetStateService;
import com.inspoworks.ats.api.model.Asset;


@Controller
public class AssetStateController implements BaseCrudController<AssetState, String>{
	
	@Autowired
	private AssetStateService service;

	@GetMapping("/assetstates")
	@Override
	public Iterable<AssetState> findAll() {
		return service.findAll();
	}

	@GetMapping("/assetstate/{id}")
	@Override
	public AssetState findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/assetstate")
	@Override
	public Result<AssetState> create(@RequestBody AssetState t) {
		return service.create(t);
	}

	@PutMapping("/assetstate")
	@Override
	public Result<AssetState> update(@RequestBody AssetState t) {
		return service.update(t);
	}

	@DeleteMapping("/assetstate/{id}")
	@Override
	public Result<AssetState> delete(@PathVariable String id) {
		return service.delete(id);
	}

	@PostMapping("/assetState/fileReader/{sheetIndex}")
	public List<AssetState> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new AssetState());
		}
			return service.fileReader(file , sheetIndex);
	}
	
	@PostMapping("/asset-state/page")
	public Page<AssetState> assetStatePagination(@RequestBody PageRequestData t) {

		return service.assetStatePagination(t);
	}
}
