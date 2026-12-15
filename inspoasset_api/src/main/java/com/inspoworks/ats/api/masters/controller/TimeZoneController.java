package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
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
import com.inspoworks.ats.api.masters.model.TimeZone;
import com.inspoworks.ats.api.masters.service.TimeZoneService;

import io.swagger.annotations.Api; 

@RestController
@CrossOrigin
@Api(tags = "TimeZone")
public class TimeZoneController implements BaseCrudController<TimeZone, String>{

	
	@Autowired
	private TimeZoneService service;
	
	@GetMapping("/timeZone")
	@Override
	public Iterable<TimeZone> findAll() { 
		return service.findAll();
	}

	@GetMapping("/timeZone/{id}")
	@Override
	public TimeZone findById(@PathVariable String id) { 
		return service.findById(id);
	}

	@PostMapping("/timeZone")
	@Override
	public Result<TimeZone> create(@RequestBody TimeZone t) {
		return service.create(t);
	}

	@PutMapping("/timeZone")
	@Override
	public Result<TimeZone> update(@RequestBody TimeZone t) {
		return service.update(t);
	}

	@DeleteMapping("/timeZone/{id}")
	@Override
	public Result<TimeZone> delete(@PathVariable String id) {
		return service.delete(id);
	}
	
	@PostMapping("/timeZone/fileReader/{sheetIndex}")
	public List<TimeZone> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new TimeZone());
		}
			return service.fileReader(file , sheetIndex);
	}

}
