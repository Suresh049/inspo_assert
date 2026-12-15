package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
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

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.State;
import com.inspoworks.ats.api.masters.service.StateService;
import com.inspoworks.ats.api.model.Asset;

@RestController()
public class StateController implements BaseCrudController<State, String> {

	private Logger logger = LogManager.getLogger(StateController.class);

	@Autowired(required = true)
	private StateService stateService;

//	@GetMapping(value = "/states")
	@Override
	public Iterable<State> findAll() {
		try {
			return stateService.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@GetMapping(value = "/states")
	public List<State> findAllDetails() {
		try {
			return stateService.findAllDetails();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@GetMapping(value = "/state/{id}")
	@Override
	public State findById(@PathVariable String id) {
		try {
			return stateService.findById(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@GetMapping(value = "/state/country/{countryCode}")
	public List<State> findByCountryCode(@PathVariable String countryCode) {
		try {
			return stateService.findByCountryCode(countryCode);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	@PostMapping(value = "/state")
	@Override
	@ResponseBody
	public Result<State> create(@RequestBody State t) {
		try {
			return stateService.create(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@PutMapping(value = "/state")
	@Override
	@ResponseBody
	public Result<State> update(@RequestBody State t) {
		try {

			return stateService.update(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@DeleteMapping(value = "/state/{id}")
@Override
public Result<State> delete(@PathVariable String id) {

    return stateService.delete(id);
}

	@PostMapping("/state/fileReader/{sheetIndex}")
	public List<State> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new State());
		}
			return stateService.fileReader(file , sheetIndex);
	}
	
	@PostMapping("/state/page")
	public Page<State> statePagination(@RequestBody PageRequestData t) {

		return stateService.statePagination(t);
	}
}
