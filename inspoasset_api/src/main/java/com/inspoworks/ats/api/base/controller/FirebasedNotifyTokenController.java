package com.inspoworks.ats.api.base.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.model.FirebasedNotifyToken;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.FirebasedNotifyTokenService;

@RestController
public class FirebasedNotifyTokenController implements BaseCrudController<FirebasedNotifyToken, Long> {

	public final FirebasedNotifyTokenService firebasedNotifyTokenService;

	FirebasedNotifyTokenController(FirebasedNotifyTokenService firebasedNotifyTokenService) {
		this.firebasedNotifyTokenService = firebasedNotifyTokenService;
	}
	
	
	@Override
	public Iterable<FirebasedNotifyToken> findAll() {

		return null;
	}

	@Override
	public FirebasedNotifyToken findById(Long id) {
		return null;
	}

	@PostMapping("/notification-token")
	@Override
	public Result<FirebasedNotifyToken> create(@RequestBody FirebasedNotifyToken t) {
		return  firebasedNotifyTokenService.create(t);
	}

	@Override
	public Result<FirebasedNotifyToken> update(FirebasedNotifyToken t) {

		return null;
	}

	@Override
	public Result<FirebasedNotifyToken> delete(Long id) {

		return null;
	}

}
