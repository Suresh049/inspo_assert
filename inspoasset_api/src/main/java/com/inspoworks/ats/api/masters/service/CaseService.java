package com.inspoworks.ats.api.masters.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Case;
import com.inspoworks.ats.api.masters.repository.CaseRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class CaseService implements BaseService<Case, String> {

	private Logger logger = LogManager.getLogger(CaseService.class);

	@Autowired
	private CaseRepository caseRepository;

	@Autowired
	private UserRepository userRepository;

	@Override
	public List<Case> findAll() {
		try {
			return caseRepository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Case findById(String id) {
		try {
			Optional<Case> caseEntity = caseRepository.findById(id);
			if (caseEntity.isPresent()) {
				return caseEntity.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<Case> create(Case t) {
		Result<Case> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				// Check if case number already exists
				Case existingCase = caseRepository.findByCaseNumber(t.getCaseNumber());
				if (existingCase != null) {
					result.setCode("1111");
					result.setMessage("Case number already exists");
					return result;
				}

				t.setCaseId(CommonUtil.getID("CAS", caseRepository.count()));
				
				CommonUtil.setCreatedOn(t);
				caseRepository.save(t);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(t);
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error creating case: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<Case> update(Case t) {
		Result<Case> result = new Result<>();
		try {
			Optional<Case> existingCase = caseRepository.findById(t.getCaseId());
			if (existingCase.isPresent()) {
				Case caseToUpdate = existingCase.get();

				// Check if case number is being changed and if it already exists
				if (!caseToUpdate.getCaseNumber().equals(t.getCaseNumber())) {
					Case caseWithNumber = caseRepository.findByCaseNumber(t.getCaseNumber());
					if (caseWithNumber != null && !caseWithNumber.getCaseId().equals(t.getCaseId())) {
						result.setCode("1111");
						result.setMessage("Case number already exists");
						return result;
					}
				}

				caseToUpdate.setCaseNumber(t.getCaseNumber());
				caseToUpdate.setCaseTitle(t.getCaseTitle());
				caseToUpdate.setCaseType(t.getCaseType());
				caseToUpdate.setStatus(t.getStatus());
				caseToUpdate.setDescription(t.getDescription());
				caseToUpdate.setOpenedDate(t.getOpenedDate());
				caseToUpdate.setClosedDate(t.getClosedDate());
				caseToUpdate.setCourtName(t.getCourtName());
				caseToUpdate.setCourtCaseNumber(t.getCourtCaseNumber());
				caseToUpdate.setInvestigatingAgency(t.getInvestigatingAgency());
				caseToUpdate.setAssignedTo(t.getAssignedTo());
				caseToUpdate.setNotes(t.getNotes());

				CommonUtil.setModifiedOn(caseToUpdate);
				caseRepository.save(caseToUpdate);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(caseToUpdate);
			} else {
				result.setCode("1111");
				result.setMessage("Case not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error updating case: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

@Override
public Result<Case> delete(String id) {
    Result<Case> result = new Result<>();
    try {
        Optional<Case> caseEntity = caseRepository.findById(id);
        if (caseEntity.isPresent()) {
            Case caseObj = caseEntity.get();
            if ("INACTIVE".equals(caseObj.getStatus())) {
                caseObj.setStatus("ACTIVE");
                result.setMessage("Case Activated Successfully");
            } else {
                caseObj.setStatus("INACTIVE");
                result.setMessage("Case Deactivated Successfully");
            }
            caseRepository.save(caseObj);
            result.setCode("0000");
        } else {
            result.setCode("1111");
            result.setMessage("Case not found");
        }
    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage("Error deleting case: " + e.getMessage());
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}
	public List<Case> findByCaseType(String caseType) {
		try {
			return caseRepository.findByCaseType(caseType);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public List<Case> findByStatus(String status) {
		try {
			return caseRepository.findByStatus(status);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public List<Case> findByCaseTypeAndStatus(String caseType, String status) {
		try {
			return caseRepository.findByCaseTypeAndStatus(caseType, status);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	// public Page<Case> casesPagination(PageRequestData t) {
	// 	Pageable pageable = PageRequest.of(
	//             t.getPage(),
	//             t.getSize()
	//     );

	//     if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	//         return caseRepository.findBySearchData(t.getSearch(), pageable);
	//     } else {
	//         return caseRepository.findAllPages(pageable);
	//     }
	// }


public Page<Case> casesPagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(t.getPage(), t.getSize());

    Page<Case> cases;
    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch())) {
        cases = caseRepository.findBySearchData(t.getSearch(), pageable);
    } else {
        cases = caseRepository.findAllPages(pageable);
    }

    
    Set<String> userIds = cases.getContent().stream()
            .map(Case::getAssignedTo)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());

   
    Map<String, User> userMap = userRepository.findAllById(userIds)
            .stream()
            .collect(Collectors.toMap(User::getUserId, u -> u));

 
    cases.getContent().forEach(c -> {
        User user = userMap.get(c.getAssignedTo());
        if (user != null) {
            String fullName = user.getFirstName() + " " + user.getLastName();
            c.setAssignedToName(fullName.trim());
        }
    });

    return cases;
}

}
