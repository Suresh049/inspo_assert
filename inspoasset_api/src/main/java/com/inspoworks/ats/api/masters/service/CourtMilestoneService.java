package com.inspoworks.ats.api.masters.service;

import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.CourtMilestone;
import com.inspoworks.ats.api.masters.repository.CourtMilestoneRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class CourtMilestoneService implements BaseService<CourtMilestone, String> {

	private Logger logger = LogManager.getLogger(CourtMilestoneService.class);

	@Autowired
	private CourtMilestoneRepository courtMilestoneRepository;

	@Autowired
	private UserRepository userRepository;

	@Override
	public List<CourtMilestone> findAll() {
		try {
			return courtMilestoneRepository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public CourtMilestone findById(String id) {
		try {
			Optional<CourtMilestone> milestone = courtMilestoneRepository.findById(id);
			if (milestone.isPresent()) {
				return milestone.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<CourtMilestone> create(CourtMilestone t) {
		Result<CourtMilestone> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				t.setMilestoneId(CommonUtil.getID("MST", courtMilestoneRepository.count()));
				
				t.setScheduledBy(user.getUserId());
				CommonUtil.setCreatedOn(t);
				courtMilestoneRepository.save(t);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(t);
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error creating milestone: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<CourtMilestone> update(CourtMilestone t) {
		Result<CourtMilestone> result = new Result<>();
		try {
			Optional<CourtMilestone> existingMilestone = courtMilestoneRepository.findById(t.getMilestoneId());
			if (existingMilestone.isPresent()) {
				CourtMilestone milestoneToUpdate = existingMilestone.get();
				milestoneToUpdate.setCaseId(t.getCaseId());
				milestoneToUpdate.setMilestoneType(t.getMilestoneType());
				milestoneToUpdate.setMilestoneDate(t.getMilestoneDate());
				milestoneToUpdate.setDescription(t.getDescription());
				milestoneToUpdate.setOutcome(t.getOutcome());
				milestoneToUpdate.setNotes(t.getNotes());
				milestoneToUpdate.setScheduledBy(t.getScheduledBy());

				CommonUtil.setModifiedOn(milestoneToUpdate);
				courtMilestoneRepository.save(milestoneToUpdate);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(milestoneToUpdate);
			} else {
				result.setCode("1111");
				result.setMessage("Milestone not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error updating milestone: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<CourtMilestone> delete(String id) {
		Result<CourtMilestone> result = new Result<>();
		try {
			Optional<CourtMilestone> milestone = courtMilestoneRepository.findById(id);
			if (milestone.isPresent()) {
				courtMilestoneRepository.delete(milestone.get());
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYDELETED);
			} else {
				result.setCode("1111");
				result.setMessage("Milestone not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error deleting milestone: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public List<CourtMilestone> findByCaseId(String caseId) {
		try {
			return courtMilestoneRepository.findByCaseIdOrderByMilestoneDateAsc(caseId);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

}
