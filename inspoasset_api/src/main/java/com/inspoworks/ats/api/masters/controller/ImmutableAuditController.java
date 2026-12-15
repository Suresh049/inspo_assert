package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.ImmutableAuditLog;
import com.inspoworks.ats.api.masters.service.ImmutableAuditService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1/audit")
public class ImmutableAuditController {

	@Autowired
	private ImmutableAuditService service;

	@PostMapping("/immutable")
	public Result<ImmutableAuditLog> createImmutableLog(@RequestParam String auditLogId) {
		return service.createImmutableLog(auditLogId);
	}

	@GetMapping("/verify/{logId}")
	public Result<Boolean> verifyLogIntegrity(@PathVariable String logId) {
		return service.verifyLogIntegrity(logId);
	}

	@GetMapping("/chain/{entityType}/{entityId}")
	public List<ImmutableAuditLog> getAuditChain(@PathVariable String entityType,
			@PathVariable String entityId) {
		return service.getAuditChain(entityType, entityId);
	}

}
