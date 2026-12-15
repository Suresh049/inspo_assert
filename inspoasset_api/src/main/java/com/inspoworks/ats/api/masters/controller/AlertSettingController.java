package com.inspoworks.ats.api.masters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.AlertSetting;
import com.inspoworks.ats.api.masters.service.AlertSettingService;

@RestController
@CrossOrigin
public class AlertSettingController implements BaseCrudController<AlertSetting, String>{
	
	@Autowired
	private AlertSettingService service;

	@GetMapping("/alertSetting")
	@Override
	public Iterable<AlertSetting> findAll() {
		return service.findAll();
	}

	@GetMapping("/alertSetting/{id}")
	@Override
	public AlertSetting findById(@PathVariable String id) {
 		return service.findById(id);
	}

	@PostMapping("/alertSetting")
	@Override
	public Result<AlertSetting> create(@RequestBody AlertSetting t) {
 		return service.create(t);
	}

	@PutMapping("/alertSetting")
	@Override
	public Result<AlertSetting> update(@RequestBody AlertSetting t) {
 		return service.update(t);
	}

	@DeleteMapping("/alertSetting/{id}")
	@Override
	public Result<AlertSetting> delete(@PathVariable String id) {
 		return service.delete(id);
	}

}
