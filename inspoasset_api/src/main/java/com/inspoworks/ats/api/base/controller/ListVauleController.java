package com.inspoworks.ats.api.base.controller;

import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.ListValue;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.ListValueService;
import com.inspoworks.ats.api.masters.repository.VendorRepository;

@RestController()
@CrossOrigin
public class ListVauleController implements BaseCrudController<ListValue, String> {

	private Logger logger = LogManager.getLogger(ListVauleController.class);

	public final ListValueService service;

	public final VendorRepository vendorRepository;

	ListVauleController(ListValueService service, VendorRepository vendorRepository) {
		this.service = service;
		this.vendorRepository = vendorRepository;
	}

	@GetMapping(value = "/listvalues")
	@Override
	public Iterable<ListValue> findAll() {
		try {
			return service.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@GetMapping(value = "/listvalue/{id}")
	@Override
	public ListValue findById(@PathVariable String id) {
		try {
			return service.findById(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@PostMapping(value = "/listvalue")
	@Override
	@ResponseBody
	public Result<ListValue> create(@RequestBody ListValue t) {
		try {

			return service.create(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@PutMapping(value = "/listvalue")
	@Override
	@ResponseBody
	public Result<ListValue> update(@RequestBody ListValue t) {
		try {

			return service.update(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@DeleteMapping(value = "/listvalue/{id}")
	@Override
	public Result<ListValue> delete(@PathVariable String id) {
		Result<ListValue> result = new Result<>();
		try {
			service.delete(id);
			result.setCode(StringIteration.SUCCESS_CODE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error(StringIteration.SPACE, e);
		}
		return result;

	}

	@GetMapping(value = "/dropdown_list_value/{s}")
	public Map<String, List<?>> getListValues(@PathVariable String[] s) {
		return service.masterDataList(s);
	}

}
