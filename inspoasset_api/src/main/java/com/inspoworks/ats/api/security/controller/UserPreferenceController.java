package com.inspoworks.ats.api.security.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.UserPreference;
import com.inspoworks.ats.api.security.service.UserPreferenceService; 

@RestController 
public class UserPreferenceController implements BaseCrudController<UserPreference, String>{

	
	@Autowired(required = true)
	private UserPreferenceService service;
	
	@GetMapping("/userPreferences")
	@Override	
	public Iterable<UserPreference> findAll() { 
		return service.findAll();
	}

	@GetMapping("/userPreference/{id}")
	@Override
	public UserPreference findById(@PathVariable String id) {  
		return service.findById(id);
	}
	
	@GetMapping("/userPreference") 
	public Result<UserPreference> findByUser(){  
		return service.findByUser();
	}

	@PostMapping("/userPreference")
	@Override
	public Result<UserPreference> create(@RequestBody UserPreference t) { 
		return service.create(t);
	}
	
	@GetMapping("/findTimezones/{countryCode}")
	public List<String> findTimeZone(@PathVariable String countryCode){
		return service.findTimeZonesByCountryCode(countryCode);
	}

	@PutMapping("/updateUserPreference")
	@Override
	public Result<UserPreference> update(@RequestBody UserPreference t) { 
		System.err.println(t);
		return service.update(t);
	}

	@DeleteMapping("/userPreference/{id}")
	@Override
	public Result<UserPreference> delete(@PathVariable String id) { 
		return service.delete(id);
	}

}
