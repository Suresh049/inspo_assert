package com.inspoworks.ats.api.security.controller;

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
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.security.model.Role;
import com.inspoworks.ats.api.security.service.RoleService;


@RestController
public class RoleController implements BaseCrudController<Role, String> {

	private Logger logger = LogManager.getLogger(RoleController.class);

	@Autowired(required = true)
	private RoleService roleService;


	@GetMapping(value = "/roles")
	@Override
	@ResponseBody
	public Iterable<Role> findAll() {
		return roleService.findAll();
	}

	@GetMapping(value = "/role/{id}")
	@Override
	public Role findById(@PathVariable String id) {
		try {
			return roleService.findById(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@GetMapping(value = "/role/findByRoleId/{roleId}")
	public Role findByRoleId(@PathVariable String roleId) {
		try {
			return roleService.findByRoleId(roleId);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@PostMapping(value = "/role")
	@Override
	@ResponseBody
	public Result<Role> create(@RequestBody Role t) {
		return roleService.create(t);
	}

	@PutMapping(value = "/role")
	@Override
	@ResponseBody
	public Result<Role> update(@RequestBody Role t) {
		try {
			return roleService.update(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
			Result<Role> result = new Result<>();
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			return result;
		}
	}

	@DeleteMapping(value = "/role/deleteBy/{roleId}")
	@Override
	public Result<Role> delete(@PathVariable String roleId) {
		return roleService.delete(roleId);
	}
	
	@DeleteMapping(value = "/role/{roleId}")
	public Result<Role> deleteId(@PathVariable String roleId) {
		return roleService.delete(roleId);
	}
	
	@PostMapping("/role/page")
	public Page<Role> rolePagination(@RequestBody PageRequestData t) {

		return roleService.rolePagination(t);
	}
}
