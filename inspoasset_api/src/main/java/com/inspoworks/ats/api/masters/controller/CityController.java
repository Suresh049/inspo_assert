package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.City;
import com.inspoworks.ats.api.masters.service.CityService;
import com.inspoworks.ats.api.model.Asset;

@RestController()
public class CityController implements BaseCrudController<City, String>{
	
	private Logger logger = LogManager.getLogger(CityController.class);
	
	@Autowired(required = true)
	private CityService cityService;

	
	@Override
	public List<City> findAll() {
		try {
			return cityService.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}
	
	
	@GetMapping(value = "/cities")
	public List<City> findAllDetails() {
		try {
			return cityService.findAllDetails();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}
	
	
	@GetMapping(value = "/city_list_value")
	public Iterable<Map<String, String>> cityListValue() {
		try {
			return cityService.findAll().stream().map(o -> { HashMap<String, String> map = new HashMap<>(); map.put(Constants.CITYCODE,o.getCityCode()); map.put(Constants.CITYNAME,o.getCityName()); return map;}).collect(Collectors.toList());
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@GetMapping(value = "/city/{id}")
	@Override
	public City findById(@PathVariable String id) {
		try {
			return cityService.findById(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
	
	@GetMapping(value = "/city/state/{stateCode}")
	public List<City> findByStateCode(@PathVariable String stateCode) {
		try {
			return cityService.findByStateCode(stateCode);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	@PostMapping(value = "/city")
	@Override
	@ResponseBody
	public Result<City> create(@RequestBody City t) {
		
		return cityService.create(t);
	}

	@PutMapping(value = "/city")
	@Override
	@ResponseBody
	public Result<City> update(@RequestBody City t) {
		
		return cityService.update(t);
	}
	@DeleteMapping(value = "/city/{id}")
	@Override
	public Result<City> delete(@PathVariable String id) {
		Result<City> result = null;
		try {
			result = cityService.delete(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return result;

	}

	@PostMapping("/city/fileReader/{sheetIndex}")
	public List<City> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new City());
		}
			return cityService.fileReader(file , sheetIndex);
	}
	
	@PostMapping("/city/page")
	public Page<City> cityPagination(@RequestBody PageRequestData t) {

		return cityService.cityPagination(t);
	}
}
