package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Building;
import com.inspoworks.ats.api.masters.service.BuildingService;
import com.inspoworks.ats.api.model.Asset;


@RestController()
public class BuildingController implements BaseCrudController<Building, String> {

	private Logger logger = LogManager.getLogger(BuildingController.class);

	@Autowired(required = true)
	private BuildingService service;

	@GetMapping(value = "/buildings")
	@Override
	public Iterable<Building> findAll() {
		try {
			return service.findAll();
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	
	@GetMapping(value = "/building/{id}")
	@Override
	public Building findById(@PathVariable String id) {
		try {
			return service.findById(id);
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	

	@DeleteMapping(value = "/building/{id}")
	@Override
	public Result<Building> delete(@PathVariable String id) {
		Result<Building> result = null;
		try {
			result = service.delete(id);
		} catch (Exception e) {
			logger.error("", e);
		}
		return result;
	}

	@PostMapping(value = "/building")
	@Override
	@ResponseBody
	public Result<Building> create(@RequestBody Building t) {
		try {
 			return service.create(t);
		} catch (Exception e) {
 			logger.error("", e);
		}
		return null;
	}


	@PutMapping(value = "/building")
@Override
@ResponseBody
public Result<Building> update(@RequestBody Building t) {
    try {
        return service.update(t);
    } catch (Exception e) {
        logger.error("", e);
        Result<Building> error = new Result<>();
        error.setCode("1111");
        error.setMessage("Unexpected error: " + e.getMessage());
        return error; 
    }
}
	@GetMapping(value = "/branch-building/{site}")
	public List<Building> findByBranchId(@PathVariable String site) {
		try {
			return service.findByBranchId(site);
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}
	
	@PostMapping("/building/fileReader/{sheetIndex}")
	public List<Building> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new Building());
		}
			return service.fileReader(file , sheetIndex);
	}
	
	@PostMapping("/building/page")
	public Page<Building> buildingPagination(@RequestBody PageRequestData t) {

		return service.buildingPagination(t);
	}

}
