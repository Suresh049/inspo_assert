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
import org.springframework.web.bind.annotation.CrossOrigin;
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
import com.inspoworks.ats.api.masters.model.Country;
import com.inspoworks.ats.api.masters.service.CountryService;
import com.inspoworks.ats.api.model.Asset;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;

@RestController()
@CrossOrigin
@Api(tags = "Country")
public class CountryController implements BaseCrudController<Country, String> {

	private Logger logger = LogManager.getLogger(CountryController.class);

	@Autowired(required = true)
	private CountryService countryService;

    @GetMapping("/Country")
	@Override
	public Iterable<Country> findAll() {
		try {
			return countryService.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	// @GetMapping(value = "/countries")
	// public Stream<Country> findAllDetails() {
	// 	try {
	// 		return countryService.findAllDetails();
	// 	} catch (Exception e) {
	// 		logger.error(StringIteration.SPACE, e);
	// 	}
	// 	return null;
	// }

	@GetMapping(value = "/countries")
public List<Country> findAllDetails() {
    try {
        return countryService.findAllDetails();
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return List.of(); 
}
	@GetMapping(value = "/country/{id}")
	@Override
	@ApiOperation(value = "Get one existing country with the GET method")
	public Country findById(@PathVariable String id) {
		try {
			return countryService.findById(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@PostMapping(value = "/country")
	@Override
	@ResponseBody
	@ApiOperation(value = "Create a new Country with the POST method")
	public Result<Country> create(@RequestBody Country t) {
		try {

			return countryService.create(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@PutMapping(value = "/country")
	@Override
	@ResponseBody
	@ApiOperation(value = "Update an existing Country with the PUT method")
	public Result<Country> update(@RequestBody Country t) {
		try {

			return countryService.update(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@DeleteMapping(value = "/country/{id}")
	@Override
	@ApiOperation(value = "Delete an existing Country with the DELETE method")
	public Result<Country> delete(@PathVariable String id) {
    	return countryService.delete(id);
	}
	@PostMapping("/country/fileReader/{sheetIndex}")
	public List<Country> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new Country());
		}
			return countryService.fileReader(file , sheetIndex);
	}
	@PostMapping("/country/page")
	public Page<Country> countryPagination(@RequestBody PageRequestData t) {

		return countryService.countryPagination(t);
	}
}
