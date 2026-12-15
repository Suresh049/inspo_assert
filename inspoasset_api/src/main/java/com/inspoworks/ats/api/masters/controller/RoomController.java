package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.DisposalMethod;
import com.inspoworks.ats.api.masters.model.Room;
import com.inspoworks.ats.api.masters.service.RoomService;


@RestController()
public class RoomController implements BaseCrudController<Room, String> {

	private Logger logger = LogManager.getLogger(RoomController.class);

	@Autowired(required = true)
	private RoomService service;
	
	
	
	@GetMapping(value = "/rooms")
	@Override
	public Iterable<Room> findAll() {
		try {
			return service.findAll();
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	
	
	@GetMapping(value = "/room/{id}")
	@Override
	public Room findById(@PathVariable String id) {
		try {
			return service.findById(id);
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@DeleteMapping(value = "/room/{id}")
	@Override
	public Result<Room> delete(@PathVariable String id) {
		Result<Room> result = null;
		try {
			result = service.delete(id);
		} catch (Exception e) {
			logger.error("", e);
		}
		return result;
	}

	@PostMapping(value = "/room")
	@Override
	@ResponseBody
	public Result<Room> create(@RequestBody Room t) {
		try {
			return service.create(t);
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@PutMapping(value = "/room")
	@Override
	@ResponseBody
	public Result<Room> update(@RequestBody Room t) {
		try {
			return service.update(t);
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}
	
	@GetMapping(value = "/room-building/{buildingId}")
	public List<Room> findByBuildingId(@PathVariable String buildingId) {
		try {
			return service.findByBuildingId(buildingId);
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}
	
	@PostMapping("/room/fileReader/{sheetIndex}")
	public List<Room> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new Room());
		}
			return service.fileReader(file , sheetIndex);
	}
	
	
	@PostMapping("/room/page")
	public Page<Room> findAllWithPagination(@RequestBody PageRequestData t) {

	    Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    return service.search(t.getSearch(), pageable);
	}

}
