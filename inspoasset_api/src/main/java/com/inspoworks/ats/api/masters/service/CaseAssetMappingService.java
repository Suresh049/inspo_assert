package com.inspoworks.ats.api.masters.service;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Comparator;


import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.CaseAssetMapping;
import com.inspoworks.ats.api.masters.repository.CaseAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.CaseRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.masters.model.Case;

@Component
public class CaseAssetMappingService {

	private Logger logger = LogManager.getLogger(CaseAssetMappingService.class);

	@Autowired
	private CaseAssetMappingRepository caseAssetMappingRepository;

	@Autowired
	private UserRepository userRepository;
	@Autowired
	private AssetLifecycleStatusService lifecycleStatusService;

	@Autowired
	private CaseRepository caseRepository;

	public Result<CaseAssetMapping> linkAssetToCase(String caseId, String assetId, String linkReason, String status) {
		Result<CaseAssetMapping> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				// Check if mapping already exists
				CaseAssetMapping existingMapping = caseAssetMappingRepository.findByCaseIdAndAssetId(caseId, assetId);
				if (existingMapping != null) {
					result.setCode("1111");
					result.setMessage("Asset is already linked to this case");
					return result;
				}

				CaseAssetMapping mapping = new CaseAssetMapping();
				mapping.setId(CommonUtil.getID());
				mapping.setCaseId(caseId);
				mapping.setAssetId(assetId);
				mapping.setLinkReason(linkReason);
				mapping.setStatus(status != null ? status : "ACTIVE");
				mapping.setLinkedDate(new Date());
				mapping.setLinkedBy(user.getUserId());
				
				CommonUtil.setCreatedOn(mapping);

				caseAssetMappingRepository.save(mapping);

				// Integrate with lifecycle status: If status is FORFEITED, update asset
				// lifecycle status
				if ("FORFEITED".equals(status)) {
					try {
						lifecycleStatusService.changeLifecycleStatus(assetId, "FORFEITED",
								"Asset forfeited via case linking: " + linkReason, null);
					} catch (Exception e) {
						logger.warn("Error updating lifecycle status during case linking: " + e.getMessage());
					}
				}

				result.setCode("0000");
				result.setMessage("Asset linked to case successfully");
				result.setData(mapping);
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error linking asset to case: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public Result<CaseAssetMapping> updateMapping(String mappingId, String status, String linkReason) {
		Result<CaseAssetMapping> result = new Result<>();
		try {
			Optional<CaseAssetMapping> existingMapping = caseAssetMappingRepository.findById(mappingId);
			if (existingMapping.isPresent()) {
				CaseAssetMapping mapping = existingMapping.get();
				if (status != null) {
					mapping.setStatus(status);
				}
				if (linkReason != null) {
					mapping.setLinkReason(linkReason);
				}
				CommonUtil.setModifiedOn(mapping);
				caseAssetMappingRepository.save(mapping);
				result.setCode("0000");
				result.setMessage("Mapping updated successfully");
				result.setData(mapping);
			} else {
				result.setCode("1111");
				result.setMessage("Mapping not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error updating mapping: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public Result<CaseAssetMapping> unlinkAsset(String mappingId) {
		Result<CaseAssetMapping> result = new Result<>();
		try {
			Optional<CaseAssetMapping> mapping = caseAssetMappingRepository.findById(mappingId);
			if (mapping.isPresent()) {
				caseAssetMappingRepository.delete(mapping.get());
				result.setCode("0000");
				result.setMessage("Asset unlinked from case successfully");
			} else {
				result.setCode("1111");
				result.setMessage("Mapping not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error unlinking asset: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public List<CaseAssetMapping> getAssetsByCaseId(String caseId) {
		try {
			return caseAssetMappingRepository.findByCaseId(caseId);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	// public List<CaseAssetMapping> getCasesByAssetId(String assetId) {
	// 	try {
	// 		return caseAssetMappingRepository.findByAssetId(assetId);
	// 	} catch (Exception e) {
	// 		logger.error(StringIteration.SPACE, e);
	// 	}
	// 	return null;
	// }
public List<CaseAssetMapping> getCasesByAssetId(String assetId) {
    try {
        List<CaseAssetMapping> mappings = caseAssetMappingRepository.findByAssetId(assetId);

        if (mappings != null && !mappings.isEmpty()) {
            for (CaseAssetMapping mapping : mappings) {
                if (mapping.getCaseId() != null) {
                    Optional<Case> caseOpt = caseRepository.findById(mapping.getCaseId());
                    if (caseOpt.isPresent()) {
                        Case c = caseOpt.get();
                        mapping.setCaseNumber(c.getCaseNumber());
                        mapping.setCaseTitle(c.getCaseTitle());
                        mapping.setCaseType(c.getCaseType());
                    }
                }
            }
            mappings.sort(Comparator.comparing(CaseAssetMapping::getCaseId));
        }

        return mappings;
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return null;
}
	public List<CaseAssetMapping> getAssetsByCaseIdAndStatus(String caseId, String status) {
		try {
			return caseAssetMappingRepository.findByCaseIdAndStatus(caseId, status);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

}
