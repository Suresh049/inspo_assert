package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Make;
import com.inspoworks.ats.api.masters.model.Model;
import com.inspoworks.ats.api.masters.service.ModelService;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;

@Controller
public class ModelController implements BaseCrudController<Model, String>{

	@Autowired
	private ModelService service;
	
	@GetMapping("/models")
	@Override
	public Iterable<Model> findAll() {
		return service.findAll();
	}

	@GetMapping("/models/active")
	public List<Model> findActiveModels() {
    	return service.findActiveModels();
	}
	@GetMapping("/model/{id}")
	@Override
	public Model findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/model")
	@Override
	public Result<Model> create(@RequestBody Model t) {
		return service.create(t);
	}

	@PutMapping("/model")
	@Override
	public Result<Model> update(@RequestBody Model t) {
		return service.update(t);
	}

	@DeleteMapping("/model/{id}")
	@Override
	public Result<Model> delete(@PathVariable String id) {
		return service.delete(id);
	}
	
	@GetMapping("/assetmodel/{assetId}")
	public List<Model> findAssetModel(@PathVariable String assetId) {
		return service.findAssetModel(assetId);
	} 
	
	@PostMapping("/model/fileReader/{sheetIndex}")
	public List<Model> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new Model());
		}
			return service.fileReader(file , sheetIndex);
	}

	@PostMapping("/model/page")
	public Page<Model> findAllWithPagination(@RequestBody PageRequestData t) {

	    Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    return service.search(t.getSearch(), pageable);
	}
}
