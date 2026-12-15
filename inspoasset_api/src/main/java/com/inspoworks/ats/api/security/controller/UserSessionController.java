package com.inspoworks.ats.api.security.controller;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.security.model.UserSession;
import com.inspoworks.ats.api.security.service.UserSessionService;

@RestController
public class UserSessionController implements BaseCrudController<UserSession, String> {

	private Logger logger = LogManager.getLogger(UserSessionController.class);

	@Autowired(required = true)
	private UserSessionService service;

	@GetMapping(value = "/usersessions")
	@Override
	public Iterable<UserSession> findAll() {
		try {
			return service.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@GetMapping(value = "/usersession/{id}")
	@Override
	public UserSession findById(@PathVariable String id) {
		try {
			return service.findById(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@GetMapping(value = "/usersession/user/{userId}")
	public List<UserSession> findByRoleId(@PathVariable String userId) {
		try {
			return service.getUserByUserId(userId);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	@PostMapping(value = "/usersession")
	@Override
	@ResponseBody
	public Result<UserSession> create(@RequestBody UserSession t) {
		try {
			return service.create(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@PutMapping(value = "/usersession")
	@Override
	@ResponseBody
	public Result<UserSession> update(@RequestBody UserSession t) {
		
		return null;
	}

	@DeleteMapping(value = "/usersession/{roleId}")
	@Override
	public Result<UserSession> delete(@PathVariable String roleId) {
		return service.delete(roleId);
	}
}
