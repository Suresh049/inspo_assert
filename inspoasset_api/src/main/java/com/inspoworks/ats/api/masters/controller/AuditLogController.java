package com.inspoworks.ats.api.masters.controller;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.AuditLog;
import com.inspoworks.ats.api.masters.model.AuditLogFilterRequest;
import com.inspoworks.ats.api.masters.service.AuditLogService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1/audit")
public class AuditLogController implements BaseCrudController<AuditLog, String> {

	private static final Logger logger = LogManager.getLogger(AuditLogController.class);
	
	@Autowired
	private AuditLogService service;

	// @GetMapping("/logs")
	// public Page<AuditLog> queryAuditLogs(
	// 		@RequestParam(required = false) String startDate,
	// 		@RequestParam(required = false) String endDate,
	// 		@RequestParam(required = false) String userId, 
	// 		@RequestParam(required = false) String action,
	// 		@RequestParam(required = false) String entityType, 
	// 		@RequestParam(required = false) String entityId,
	// 		@RequestParam(required = false, defaultValue = "1") int page,
	// 		@RequestParam(required = false, defaultValue = "10") int pageSize) {
		
	// 	Date parsedStartDate = new Date();// parseDateString(startDate);
	// 	Date parsedEndDate = new Date();//parseDateString(endDate);
		
	// 	return service.queryAuditLogs(parsedStartDate, parsedEndDate, userId, action, entityType, entityId, page, pageSize);
	// }
// 	@PostMapping("/logs/page")
// public Page<AuditLog> queryAuditLogs11(@RequestBody AuditLogFilterRequest request) {

//     Date parsedStartDate = parseDateString(request.getStartDate());
//     Date parsedEndDate = parseDateString(request.getEndDate());

//     return service.queryAuditLogs(
//         parsedStartDate,
//         parsedEndDate,
//         request.getUserId(),
//         request.getAction(),
//         request.getEntityType(),
//         request.getEntityId(),
//         request.getPage(),
//         request.getPageSize()
//     );
// }


@PostMapping("/logs/page")
public Page<AuditLog> queryAuditLogs(@RequestBody AuditLogFilterRequest request) {

    Date parsedStartDate = parseDateString(request.getStartDate());
    Date parsedEndDate = parseDateString(request.getEndDate());

    return service.queryAuditLogs(
        parsedStartDate,
        parsedEndDate,
        request.getUserId(),
        request.getAction(),
        request.getEntityType(),
        request.getEntityId(),
        request.getSearch(),
        request.getPage(),
        request.getPageSize()
    );
}	

/**
	 * Parse ISO 8601 date string to Date object
	 * Handles URL-encoded strings and multiple ISO 8601 formats
	 */
	private Date parseDateString(String dateString) {
		if (dateString == null || dateString.trim().isEmpty()) {
			return null;
		}
		
		try {
			// URL decode the string first (handles %3A for colons, etc.)
			String decoded = URLDecoder.decode(dateString, StandardCharsets.UTF_8.toString());
			
			// Try multiple ISO 8601 formats
			String[] formats = {
				"yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",  // 2026-01-21T14:52:59.918Z
				"yyyy-MM-dd'T'HH:mm:ss'Z'",      // 2026-01-21T14:52:59Z
				"yyyy-MM-dd'T'HH:mm:ss.SSS",     // 2026-01-21T14:52:59.918
				"yyyy-MM-dd'T'HH:mm:ss",         // 2026-01-21T14:52:59
				"yyyy-MM-dd'T'HH:mm",            // 2026-01-21T14:52
				"yyyy-MM-dd"                      // 2026-01-21
			};
			
			for (String format : formats) {
				try {
					SimpleDateFormat sdf = new SimpleDateFormat(format);
					sdf.setLenient(false);
					Date parsed = sdf.parse(decoded);
					logger.debug("Successfully parsed date: " + decoded + " using format: " + format);
					return parsed;
				} catch (ParseException e) {
					// Try next format
					continue;
				}
			}
			
			logger.warn("Failed to parse date string with any format: " + decoded);
			return null;
		} catch (Exception e) {
			logger.error("Error parsing date string: " + dateString, e);
			return null;
		}
	}

	@GetMapping("/log/{id}")
	@Override
	public AuditLog findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/log")
	@Override
	public Result<AuditLog> create(@RequestBody AuditLog auditLog) {
		return service.create(auditLog);
	}

	@GetMapping("/logs/all")
	@Override
	public Iterable<AuditLog> findAll() {
		return service.findAll();
	}

	@GetMapping("/logs/entity/{entityType}/{entityId}")
	public List<AuditLog> getEntityHistory(@PathVariable String entityType, @PathVariable String entityId) {
		return service.getEntityHistory(entityType, entityId);
	}

	// Note: Update and Delete are typically not allowed for audit logs
	// but included for interface compliance
	@Override
	public Result<AuditLog> update(@RequestBody AuditLog t) {
		return service.update(t);
	}

	@Override
	public Result<AuditLog> delete(@PathVariable String id) {
		return service.delete(id);
	}

}
