package com.inspoworks.ats.api.masters.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.AuditLog;
import com.inspoworks.ats.api.masters.model.ImmutableAuditLog;
import com.inspoworks.ats.api.masters.repository.AuditLogRepository;
import com.inspoworks.ats.api.masters.repository.ImmutableAuditLogRepository;

@Service
public class ImmutableAuditService {

	private static final Logger logger = LogManager.getLogger(ImmutableAuditService.class);

	@Autowired
	private ImmutableAuditLogRepository immutableRepository;

	@Autowired
	private AuditLogRepository auditLogRepository;

	public Result<ImmutableAuditLog> createImmutableLog(String auditLogId) {
		Result<ImmutableAuditLog> result = new Result<>();
		try {
			AuditLog auditLog = auditLogRepository.findById(auditLogId).orElse(null);
			if (auditLog == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Audit log not found");
				return result;
			}

			// Check if immutable log already exists
			ImmutableAuditLog existing = immutableRepository.findByAuditLogId(auditLogId);
			if (existing != null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Immutable log already exists for this audit log");
				result.setData(existing);
				return result;
			}

			// Get previous hash (last immutable log)
			ImmutableAuditLog lastImmutable = immutableRepository.findFirstByOrderByTimestampDesc();
			String previousHash = lastImmutable != null ? lastImmutable.getHash() : null;

			// Calculate hash
			String hash = calculateHash(auditLog, previousHash);

			ImmutableAuditLog immutableLog = new ImmutableAuditLog();
			immutableLog.setId(CommonUtil.getID());
			immutableLog.setAuditLogId(auditLogId);
			immutableLog.setHash(hash);
			immutableLog.setPreviousHash(previousHash);
			immutableLog.setTimestamp(new Date());
			immutableLog.setVerified(false);

			CommonUtil.setCreatedOn(immutableLog);
			immutableRepository.save(immutableLog);

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage("Immutable audit log created successfully");
			result.setData(immutableLog);
		} catch (Exception e) {
			logger.error("Error creating immutable audit log", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error creating immutable audit log: " + e.getMessage());
		}
		return result;
	}

	private String calculateHash(AuditLog auditLog, String previousHash) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			String data = auditLog.getId() + auditLog.getTimestamp().getTime() + auditLog.getAction()
					+ auditLog.getEntityType() + (auditLog.getEntityId() != null ? auditLog.getEntityId() : "")
					+ (previousHash != null ? previousHash : "");

			byte[] hashBytes = digest.digest(data.getBytes(StandardCharsets.UTF_8));
			return bytesToHex(hashBytes);
		} catch (Exception e) {
			logger.error("Error calculating hash", e);
			throw new RuntimeException("Error calculating hash", e);
		}
	}

	private String bytesToHex(byte[] bytes) {
		StringBuilder result = new StringBuilder();
		for (byte b : bytes) {
			result.append(String.format("%02x", b));
		}
		return result.toString();
	}

	public Result<Boolean> verifyLogIntegrity(String logId) {
		Result<Boolean> result = new Result<>();
		try {
			ImmutableAuditLog immutableLog = immutableRepository.findById(logId).orElse(null);
			if (immutableLog == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Immutable log not found");
				result.setData(false);
				return result;
			}

			AuditLog auditLog = auditLogRepository.findById(immutableLog.getAuditLogId()).orElse(null);
			if (auditLog == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Audit log not found");
				result.setData(false);
				return result;
			}

			// Recalculate hash
			String calculatedHash = calculateHash(auditLog, immutableLog.getPreviousHash());
			boolean verified = calculatedHash.equals(immutableLog.getHash());

			// Update verification status
			if (verified) {
				immutableLog.setVerified(true);
				immutableLog.setVerificationDate(new Date());
				immutableRepository.save(immutableLog);
			}

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(verified ? "Log integrity verified" : "Log has been tampered with");
			result.setData(verified);
		} catch (Exception e) {
			logger.error("Error verifying log integrity", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error verifying log integrity: " + e.getMessage());
			result.setData(false);
		}
		return result;
	}

	public List<ImmutableAuditLog> getAuditChain(String entityType, String entityId) {
		try {
			return immutableRepository.findByEntityTypeAndEntityId(entityType, entityId);
		} catch (Exception e) {
			logger.error("Error getting audit chain", e);
			return List.of();
		}
	}

}
