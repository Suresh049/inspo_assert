package com.inspoworks.ats.api.masters.service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.ConflictOfInterest;
import com.inspoworks.ats.api.masters.repository.ConflictOfInterestRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Service
public class ConflictOfInterestService implements BaseService<ConflictOfInterest, String> {

	private static final Logger logger = LogManager.getLogger(ConflictOfInterestService.class);

	@Autowired
	private ConflictOfInterestRepository repository;

	@Autowired
	private UserRepository userRepository;

	@Override
	public List<ConflictOfInterest> findAll() {
		try {
			
			return repository.findAll();
		} catch (Exception e) {
			logger.error("Error finding all conflicts of interest", e);
			return List.of();
		}
	}

	@Override
	public ConflictOfInterest findById(String id) {
		try {
			return repository.findById(id).orElse(null);
		} catch (Exception e) {
			logger.error("Error finding conflict of interest by id: " + id, e);
			return null;
		}
	}

	@Override
	public Result<ConflictOfInterest> create(ConflictOfInterest coi) {
		Result<ConflictOfInterest> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("User not found");
				return result;
			}

			// Set user info if not provided
			if (coi.getUserId() == null) {
				coi.setUserId(user.getUserId());
			}
			if (coi.getUserName() == null) {
				coi.setUserName(user.getFirstName() + " " + user.getLastName());
			}
			if (coi.getUserEmail() == null) {
				coi.setUserEmail(user.getEmail());
			}
			
			// Set default status if not provided
			if (coi.getStatus() == null) {
				coi.setStatus("PENDING");
			}

			// Set declared date
			if (coi.getDeclaredDate() == null) {
				coi.setDeclaredDate(new Date());
			}

			coi.setId(CommonUtil.getID("COI", repository.count()));
			CommonUtil.setCreatedOn(coi);
			repository.save(coi);

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage("Conflict of interest declared successfully");
			result.setData(coi);
		} catch (Exception e) {
			logger.error("Error creating conflict of interest", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error creating conflict of interest: " + e.getMessage());
		}
		return result;
	}

	@Override
	public Result<ConflictOfInterest> update(ConflictOfInterest coi) {
		Result<ConflictOfInterest> result = new Result<>();
		try {
			ConflictOfInterest existing = repository.findById(coi.getId()).orElse(null);
			if (existing == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Conflict of interest not found");
				return result;
			}

			// Update allowed fields
			if (coi.getStatus() != null) {
				existing.setStatus(coi.getStatus());
			}
			if (coi.getReviewComments() != null) {
				existing.setReviewComments(coi.getReviewComments());
			}
			if (coi.getNotes() != null) {
				existing.setNotes(coi.getNotes());
			}
			if (coi.getReviewedBy() != null) {
				existing.setReviewedBy(coi.getReviewedBy());
			}
			if (coi.getReviewedDate() != null) {
				existing.setReviewedDate(coi.getReviewedDate());
			}
if (coi.getDeclarationType() != null) existing.setDeclarationType(coi.getDeclarationType());
if (coi.getEntityType() != null)      existing.setEntityType(coi.getEntityType());
if (coi.getEntityId() != null)        existing.setEntityId(coi.getEntityId());
if (coi.getEntityName() != null)      existing.setEntityName(coi.getEntityName());
if (coi.getRelationship() != null)    existing.setRelationship(coi.getRelationship());
if (coi.getDescription() != null)     existing.setDescription(coi.getDescription());
			CommonUtil.setModifiedOn(existing);
			repository.save(existing);

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage("Conflict of interest updated successfully");
			result.setData(existing);
		} catch (Exception e) {
			logger.error("Error updating conflict of interest", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating conflict of interest: " + e.getMessage());
		}
		return result;
	}

	@Override
	public Result<ConflictOfInterest> delete(String id) {
		Result<ConflictOfInterest> result = new Result<>();
		try {
			ConflictOfInterest coi = repository.findById(id).orElse(null);
			if (coi != null) {
				repository.deleteById(id);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage("Conflict of interest deleted successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Conflict of interest not found");
			}
		} catch (Exception e) {
			logger.error("Error deleting conflict of interest", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error deleting conflict of interest: " + e.getMessage());
		}
		return result;
	}

	public List<ConflictOfInterest> getUserConflicts(String userId) {
		try {
			// return repository.findByUserId(userId);
			 return repository.findByUserIdSorted(userId);
		} catch (Exception e) {
			logger.error("Error getting user conflicts", e);
			return List.of();
		}
	}

	public Map<String, Object> checkConflict(String userId, String entityType, String entityId) {
		Map<String, Object> result = new HashMap<>();
		try {
			List<ConflictOfInterest> conflicts = repository.findActiveConflicts(userId, entityType, entityId);
			result.put("hasConflict", !conflicts.isEmpty());
			result.put("conflicts", conflicts);
			return result;
		} catch (Exception e) {
			logger.error("Error checking conflict", e);
			result.put("hasConflict", false);
			result.put("conflicts", List.of());
			return result;
		}
	}

	public Result<ConflictOfInterest> reviewConflict(String id, String status, String reviewComments) {
		Result<ConflictOfInterest> result = new Result<>();
		try {
			ConflictOfInterest coi = repository.findById(id).orElse(null);
			if (coi == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Conflict of interest not found");
				return result;
			}

			User reviewer = userRepository.findByEmail(SecurityUtil.getUserName());
			if (reviewer == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Reviewer not found");
				return result;
			}

			coi.setStatus(status);
			coi.setReviewComments(reviewComments);
			coi.setReviewedBy(reviewer.getUserId());
			coi.setReviewedDate(new Date());

			CommonUtil.setModifiedOn(coi);
			repository.save(coi);

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage("Conflict of interest reviewed successfully");
			result.setData(coi);
		} catch (Exception e) {
			logger.error("Error reviewing conflict of interest", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error reviewing conflict of interest: " + e.getMessage());
		}
		return result;
	}

	public List<ConflictOfInterest> getPendingReviews() {
		try {

			return repository.findPendingReviews();
		} catch (Exception e) {
			logger.error("Error getting pending reviews", e);
			return List.of();
		}
	}

	public List<ConflictOfInterest> findWithFilters(String userId, String status, String entityType) {
		try {
			return repository.findWithFilters(userId, status, entityType);
		} catch (Exception e) {
			logger.error("Error finding conflicts with filters", e);
			return List.of();
		}
	}

	
}
