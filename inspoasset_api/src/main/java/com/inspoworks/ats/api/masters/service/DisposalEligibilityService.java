package com.inspoworks.ats.api.masters.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.masters.model.CaseAssetMapping;
import com.inspoworks.ats.api.masters.model.DisposalEligibilityResult;
import com.inspoworks.ats.api.masters.model.DisposalMethod;
import com.inspoworks.ats.api.masters.repository.CaseAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.DisposalMethodRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;

@Service
public class DisposalEligibilityService {

	private Logger logger = LogManager.getLogger(DisposalEligibilityService.class);

	@Autowired
	private AssetRepository assetRepository;

	@Autowired
	private DisposalMethodRepository disposalMethodRepository;

	@Autowired
	private CaseAssetMappingRepository caseAssetMappingRepository;

	/**
	 * Check if an asset is eligible for disposal using a specific disposal method
	 * 
	 * @param assetId
	 * @param disposalMethodId
	 * @return DisposalEligibilityResult
	 */
	public DisposalEligibilityResult checkDisposalEligibility(String assetId, String disposalMethodId) {
		DisposalEligibilityResult result = new DisposalEligibilityResult(false, "Eligibility check failed");

		try {
			// Get asset
			Asset asset = assetRepository.findById(assetId).orElse(null);
			if (asset == null) {
				result.setReason("Asset not found");
				return result;
			}

			result.setAssetLifecycleStatus(asset.getLifecycleStatus());
			result.setAssetLegalStatus(asset.getLifecycleStatus()); // Assuming lifecycleStatus includes legal status

			// Get disposal method
			DisposalMethod disposalMethod = disposalMethodRepository.findById(disposalMethodId).orElse(null);
			if (disposalMethod == null) {
				result.setReason("Disposal method not found");
				return result;
			}

			if (!disposalMethod.getIsActive()) {
				result.setReason("Disposal method is not active");
				return result;
			}

			result.setDisposalMethodName(disposalMethod.getMethodName());

			// Check 1: Asset lifecycle status must allow disposal
			String lifecycleStatus = asset.getLifecycleStatus();
			if (lifecycleStatus == null || (!lifecycleStatus.equals("FORFEITED")
					&& !lifecycleStatus.equals("DISPOSAL_APPROVED"))) {
				result.setReason("Asset lifecycle status does not allow disposal. Current status: "
						+ (lifecycleStatus != null ? lifecycleStatus : "UNKNOWN"));
				result.addRequiredAction("Asset must be in FORFEITED or DISPOSAL_APPROVED status");
				return result;
			}

			// Check 2: Asset not already disposed
			if (asset.getDisposedDate() != null) {
				result.setReason("Asset has already been disposed");
				return result;
			}

			// Check 3: Legal status must match disposal method requirements
			if (disposalMethod.getAllowedLegalStatuses() != null
					&& !disposalMethod.getAllowedLegalStatuses().isEmpty()) {
				List<String> allowedStatuses = parseLegalStatuses(disposalMethod.getAllowedLegalStatuses());
				String assetLegalStatus = getAssetLegalStatus(asset);

				if (!allowedStatuses.isEmpty() && !allowedStatuses.contains(assetLegalStatus)) {
					result.setReason("Asset legal status (" + assetLegalStatus
							+ ") does not match disposal method requirements");
					result.addRequiredAction("Asset legal status must be one of: " + String.join(", ", allowedStatuses));
					return result;
				}
			}

			// Check 4: No pending cases linked to asset
			List<CaseAssetMapping> caseMappings = caseAssetMappingRepository.findByAssetId(assetId);
			if (caseMappings != null && !caseMappings.isEmpty()) {
				// Check if any linked cases have active status (not FORFEITED)
				boolean hasActiveCase = caseMappings.stream().anyMatch(mapping -> {
					// Check if mapping status is ACTIVE (not FORFEITED)
					return mapping != null && mapping.getStatus() != null 
						&& !mapping.getStatus().equals("FORFEITED");
				});

				if (hasActiveCase) {
					result.setReason("Asset is linked to active case(s)");
					result.addRequiredAction("Resolve or close all linked cases before disposal");
					return result;
				}
			}

			// All checks passed
			result.setEligible(true);
			result.setReason("Asset is eligible for disposal using " + disposalMethod.getMethodName());

		} catch (Exception e) {
			logger.error("Error checking disposal eligibility for asset: " + assetId, e);
			result.setReason("Error during eligibility check: " + e.getMessage());
		}

		return result;
	}

	/**
	 * Parse legal statuses from JSON string
	 */
	private List<String> parseLegalStatuses(String jsonString) {
		List<String> statuses = new ArrayList<>();
		try {
			if (jsonString != null && !jsonString.isEmpty()) {
				// Remove brackets and quotes, split by comma
				String cleaned = jsonString.replace("[", "").replace("]", "").replace("\"", "").trim();
				if (!cleaned.isEmpty()) {
					String[] parts = cleaned.split(",");
					for (String part : parts) {
						String status = part.trim();
						if (!status.isEmpty()) {
							statuses.add(status);
						}
					}
				}
			}
		} catch (Exception e) {
			logger.error("Error parsing legal statuses: " + jsonString, e);
		}
		return statuses;
	}

	/**
	 * Get asset legal status from asset
	 * This is a placeholder - actual implementation depends on how legal status is stored
	 */
	private String getAssetLegalStatus(Asset asset) {
		// For now, use lifecycleStatus as legal status indicator
		// In a real implementation, there might be a separate legalStatus field
		String lifecycleStatus = asset.getLifecycleStatus();
		if (lifecycleStatus != null) {
			if (lifecycleStatus.equals("FORFEITED")) {
				return "FORFEITED";
			} else if (lifecycleStatus.equals("DISPOSAL_APPROVED")) {
				return "DISPOSAL_PENDING";
			} else if (lifecycleStatus.equals("SEIZED")) {
				return "UNDER_INVESTIGATION";
			}
		}
		return "CLEAR"; // Default
	}

}
