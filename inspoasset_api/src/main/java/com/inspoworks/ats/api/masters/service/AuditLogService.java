package com.inspoworks.ats.api.masters.service;

import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Set;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.google.gson.Gson;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.AuditLog;
import com.inspoworks.ats.api.masters.repository.AuditLogRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Service
public class AuditLogService implements BaseService<AuditLog, String> {

	private static final Logger logger = LogManager.getLogger(AuditLogService.class);

	@Autowired
	private AuditLogRepository repository;

	@Autowired
	private UserRepository userRepository;

	private Gson gson = new Gson();

	@Override
	public List<AuditLog> findAll() {
		try {
			return repository.findAll();
		} catch (Exception e) {
			logger.error("Error finding all audit logs", e);
			return List.of();
		}
	}

	@Override
	public AuditLog findById(String id) {
		try {
			return repository.findById(id).orElse(null);
		} catch (Exception e) {
			logger.error("Error finding audit log by id: " + id, e);
			return null;
		}
	}

	@Override
	public Result<AuditLog> create(AuditLog auditLog) {
		Result<AuditLog> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				// Set user info if not provided
				if (auditLog.getUserId() == null) {
					auditLog.setUserId(user.getUserId());
				}
				if (auditLog.getUserName() == null) {
					auditLog.setUserName(user.getFirstName() + " " + user.getLastName());
				}
				if (auditLog.getUserEmail() == null) {
					auditLog.setUserEmail(user.getEmail());
				}
			}

			// Set timestamp if not provided
			if (auditLog.getTimestamp() == null) {
				auditLog.setTimestamp(new Date());
			}

			// Convert beforeValue and afterValue to JSON string if they are objects
			if (auditLog.getBeforeValue() != null && !auditLog.getBeforeValue().startsWith("{")) {
				auditLog.setBeforeValue(gson.toJson(auditLog.getBeforeValue()));
			}
			if (auditLog.getAfterValue() != null && !auditLog.getAfterValue().startsWith("{")) {
				auditLog.setAfterValue(gson.toJson(auditLog.getAfterValue()));
			}
			if (auditLog.getMetadata() != null && !auditLog.getMetadata().startsWith("{")) {
				auditLog.setMetadata(gson.toJson(auditLog.getMetadata()));
			}

			auditLog.setId(UUID.randomUUID().toString());
			CommonUtil.setCreatedOn(auditLog);
			repository.save(auditLog);

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage("Audit log created successfully");
			result.setData(auditLog);
		} catch (Exception e) {
			logger.error("Error creating audit log", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error creating audit log: " + e.getMessage());
		}
		return result;
	}

	@Override
	public Result<AuditLog> update(AuditLog auditLog) {
		Result<AuditLog> result = new Result<>();
		try {
			AuditLog existing = repository.findById(auditLog.getId()).orElse(null);
			if (existing == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Audit log not found");
				return result;
			}

			// Audit logs should generally not be updated, but if needed:
			CommonUtil.setModifiedOn(existing);
			repository.save(existing);

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage("Audit log updated successfully");
			result.setData(existing);
		} catch (Exception e) {
			logger.error("Error updating audit log", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating audit log: " + e.getMessage());
		}
		return result;
	}

	@Override
	public Result<AuditLog> delete(String id) {
		Result<AuditLog> result = new Result<>();
		try {
			AuditLog auditLog = repository.findById(id).orElse(null);
			if (auditLog != null) {
				repository.deleteById(id);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage("Audit log deleted successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Audit log not found");
			}
		} catch (Exception e) {
			logger.error("Error deleting audit log", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error deleting audit log: " + e.getMessage());
		}
		return result;
	}

	// public Page<AuditLog> queryAuditLogs(Date startDate, Date endDate, String userId, String action,
	// 		String entityType, String entityId, int page, int pageSize) {
	// 	try {
			
	// 		Pageable pageable = PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
	// 		// return repository.findWithFilters( userId, action, entityType, entityId,
	// 				// pageable);
	// 		Page<AuditLog> auditLogs = repository.findWithFilters(userId, action, entityType, entityId, pageable);

        
    //     auditLogs.getContent().forEach(log -> {
    //         if (log.getUserId() != null) {
    //             userRepository.findById(log.getUserId()).ifPresent(user -> {
    //                 log.setUserName(user.getFirstName() + " " + user.getLastName());  
    //                 log.setUserEmail(user.getEmail());      
    //             });
    //         }
    //     });

    //     return auditLogs;
					
	// 	} catch (Exception e) {
	// 		e.printStackTrace();
	// 		logger.error("Error querying audit logs", e);
	// 		return Page.empty();
	// 	}
	// }


public Page<AuditLog> queryAuditLogs(Date startDate, Date endDate, String userId, String action,
        String entityType, String entityId, String search, int page, int pageSize) {

    String normalizedSearch = (search != null && !search.trim().isEmpty()) ? search.trim() : null;

    Pageable pageable = PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "timestamp"));
    Page<AuditLog> auditLogs = repository.findWithFilters(
        userId, action, entityType, entityId, startDate, endDate, normalizedSearch, pageable);

    auditLogs.getContent().forEach(log -> {
        if (log.getUserId() != null) {
            userRepository.findById(log.getUserId()).ifPresent(user -> {
                log.setUserName(user.getFirstName() + " " + user.getLastName());
                log.setUserEmail(user.getEmail());
            });
        }
    });

    return auditLogs;
}
public List<AuditLog> getEntityHistory(String entityType, String entityId) {
		try {
			return repository.findByEntityTypeAndEntityIdOrderByTimestamp(entityType, entityId);
		} catch (Exception e) {
			logger.error("Error getting entity history", e);
			return List.of();
		}
	}

}
