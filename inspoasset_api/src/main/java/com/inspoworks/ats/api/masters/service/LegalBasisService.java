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
import com.inspoworks.ats.api.masters.model.LegalBasis;
import com.inspoworks.ats.api.masters.repository.LegalBasisRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class LegalBasisService implements BaseService<LegalBasis, String> {

	private Logger logger = LogManager.getLogger(LegalBasisService.class);

	@Autowired
	private LegalBasisRepository legalBasisRepository;

	@Autowired
	private UserRepository userRepository;

	@Override
	public List<LegalBasis> findAll() {
		try {
			return legalBasisRepository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public LegalBasis findById(String id) {
		try {
			Optional<LegalBasis> legalBasis = legalBasisRepository.findById(id);
			if (legalBasis.isPresent()) {
				return legalBasis.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<LegalBasis> create(LegalBasis t) {
		Result<LegalBasis> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				t.setLegalBasisId(CommonUtil.getID("LBS", legalBasisRepository.count()));
				
				CommonUtil.setCreatedOn(t);
				legalBasisRepository.save(t);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(t);
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error creating legal basis: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<LegalBasis> update(LegalBasis t) {
		Result<LegalBasis> result = new Result<>();
		try {
			Optional<LegalBasis> existingLegalBasis = legalBasisRepository.findById(t.getLegalBasisId());
			if (existingLegalBasis.isPresent()) {
				LegalBasis legalBasisToUpdate = existingLegalBasis.get();
				legalBasisToUpdate.setCaseId(t.getCaseId());
				legalBasisToUpdate.setBasisType(t.getBasisType());
				legalBasisToUpdate.setBasisTypeCustom(t.getBasisTypeCustom());
				legalBasisToUpdate.setDocumentNumber(t.getDocumentNumber());
				legalBasisToUpdate.setIssuedDate(t.getIssuedDate());
				legalBasisToUpdate.setIssuedBy(t.getIssuedBy());
				legalBasisToUpdate.setExpiryDate(t.getExpiryDate());
				legalBasisToUpdate.setDescription(t.getDescription());
				legalBasisToUpdate.setIsActive(t.getIsActive());

				CommonUtil.setModifiedOn(legalBasisToUpdate);
				legalBasisRepository.save(legalBasisToUpdate);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(legalBasisToUpdate);
			} else {
				result.setCode("1111");
				result.setMessage("Legal basis not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error updating legal basis: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<LegalBasis> delete(String id) {
		Result<LegalBasis> result = new Result<>();
		try {
			Optional<LegalBasis> legalBasis = legalBasisRepository.findById(id);
			if (legalBasis.isPresent()) {
				legalBasisRepository.delete(legalBasis.get());
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYDELETED);
			} else {
				result.setCode("1111");
				result.setMessage("Legal basis not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error deleting legal basis: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public List<LegalBasis> findByCaseId(String caseId) {
		try {
			return legalBasisRepository.findByCaseId(caseId);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public List<LegalBasis> findByCaseIdAndIsActive(String caseId, Boolean isActive) {
		try {
			return legalBasisRepository.findByCaseIdAndIsActive(caseId, isActive);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

}
