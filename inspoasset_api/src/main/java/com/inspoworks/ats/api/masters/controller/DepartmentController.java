package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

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

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Department;
import com.inspoworks.ats.api.masters.service.DepartmentService;
import com.inspoworks.ats.api.model.Asset;

@RestController()
public class DepartmentController implements BaseCrudController<Department, String> {

	private Logger logger = LogManager.getLogger(DepartmentController.class);

	@Autowired(required = true)
	private DepartmentService service;

	//@GetMapping(value = "/departments")
	@Override
	public Iterable<Department> findAll() {
		try {
			return service.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
	// @GetMapping(value = "/departments")
	// public Stream<Department> findAllDetails() {
	// 	try {
	// 		return service.findAllDetails();
	// 	} catch (Exception e) {
	// 		logger.error(StringIteration.SPACE, e);
	// 	}
	// 	return null;
	// }
	
	@GetMapping(value = "/departments")
	public List<Department> findAllDetails() {
    try {
        return service.findAllDetails();
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return List.of();
	}
	@GetMapping(value = "/department/{id}")
	@Override
	public Department findById(@PathVariable String id) {
		try {
			return service.findById(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@DeleteMapping(value = "/department/{id}")
	@Override
	public Result<Department> delete(@PathVariable String id) {
		Result<Department> result = null;
		try {
			result = service.delete(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@PostMapping(value = "/department")
	@Override
	@ResponseBody
	public Result<Department> create(@RequestBody Department t) {
		try {
			return service.create(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@PutMapping(value = "/department")
	@Override
	@ResponseBody
	public Result<Department> update(@RequestBody Department t) {
		try {
			return service.update(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

//	@GetMapping(value = "/departmentBranch/{branch}")
//	public List<Department> findBybranchId(@PathVariable String branch) {
//		try {
//			return service.findBybranchId(branch);
//		} catch (Exception e) {
//			logger.error(StringIteration.SPACE, e);
//		}
//		return null;
//	}
	
	@PostMapping("/department/fileReader/{sheetIndex}")
	public List<Department> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new Department());
		}
			return service.fileReader(file , sheetIndex);
	}
	@PostMapping("/department/page")
	public Page<Department> departmentPagination(@RequestBody PageRequestData t) {

		return service.departmentPagination(t);
	}
}
