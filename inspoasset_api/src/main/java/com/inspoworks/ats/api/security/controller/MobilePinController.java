package com.inspoworks.ats.api.security.controller;

 
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.security.model.MobilePin;
import com.inspoworks.ats.api.security.service.MobilePinService;


@RestController
public class MobilePinController implements BaseCrudController<MobilePin, Long> {
	
	private final MobilePinService mobilePinService;
	
	@Autowired
	public MobilePinController(MobilePinService mobilePinService) {
		this.mobilePinService = mobilePinService;		
	}

	@Override
	public List<MobilePin> findAll() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public MobilePin findById(Long id) {
		// TODO Auto-generated method stub
		return null;
	}
	
	@GetMapping(value = "/is-pin-available")
	public Result<MobilePin> checkPin() {		
		return mobilePinService.checkPin();
	}

	@PostMapping(value = "/mobile-pin")
	@Override
	public Result<MobilePin> create(@RequestBody MobilePin t) {
		return mobilePinService.create(t);
	}

	@Override
	public Result<MobilePin> update(MobilePin t) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<MobilePin> delete(Long id) {
		// TODO Auto-generated method stub
		return null;
	}
 
	
}
