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
import com.inspoworks.ats.api.masters.model.Judgment;
import com.inspoworks.ats.api.masters.repository.JudgmentRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class JudgmentService implements BaseService<Judgment, String> {

	private Logger logger = LogManager.getLogger(JudgmentService.class);

	@Autowired
	private JudgmentRepository judgmentRepository;

	@Autowired
	private UserRepository userRepository;

	@Override
	public List<Judgment> findAll() {
		try {
			return judgmentRepository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Judgment findById(String id) {
		try {
			Optional<Judgment> judgment = judgmentRepository.findById(id);
			if (judgment.isPresent()) {
				return judgment.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<Judgment> create(Judgment t) {
		Result<Judgment> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				t.setJudgmentId(CommonUtil.getID("JDG", judgmentRepository.count()));
				CommonUtil.setCreatedOn(t);
				judgmentRepository.save(t);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(t);
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error creating judgment: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<Judgment> update(Judgment t) {
		Result<Judgment> result = new Result<>();
		try {
			Optional<Judgment> existingJudgment = judgmentRepository.findById(t.getJudgmentId());
			if (existingJudgment.isPresent()) {
				Judgment judgmentToUpdate = existingJudgment.get();
				judgmentToUpdate.setCaseId(t.getCaseId());
				judgmentToUpdate.setJudgmentType(t.getJudgmentType());
				judgmentToUpdate.setJudgmentDate(t.getJudgmentDate());
				judgmentToUpdate.setJudgmentAmount(t.getJudgmentAmount());
				judgmentToUpdate.setDescription(t.getDescription());
				judgmentToUpdate.setNotes(t.getNotes());
				judgmentToUpdate.setIsFinal(t.getIsFinal());

				CommonUtil.setModifiedOn(judgmentToUpdate);
				judgmentRepository.save(judgmentToUpdate);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(judgmentToUpdate);
			} else {
				result.setCode("1111");
				result.setMessage("Judgment not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error updating judgment: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<Judgment> delete(String id) {
		Result<Judgment> result = new Result<>();
		try {
			Optional<Judgment> judgment = judgmentRepository.findById(id);
			if (judgment.isPresent()) {
				judgmentRepository.delete(judgment.get());
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYDELETED);
			} else {
				result.setCode("1111");
				result.setMessage("Judgment not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error deleting judgment: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public List<Judgment> findByCaseId(String caseId) {
		try {
			return judgmentRepository.findByCaseId(caseId);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public List<Judgment> findByCaseIdAndIsFinal(String caseId, Boolean isFinal) {
		try {
			return judgmentRepository.findByCaseIdAndIsFinal(caseId, isFinal);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

}
