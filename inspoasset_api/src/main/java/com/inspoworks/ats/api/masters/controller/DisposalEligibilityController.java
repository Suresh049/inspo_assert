package com.inspoworks.ats.api.masters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.DisposalEligibilityResult;
import com.inspoworks.ats.api.masters.service.DisposalEligibilityService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1/disposal")
public class DisposalEligibilityController {

	@Autowired
	private DisposalEligibilityService eligibilityService;

	@PostMapping("/checkEligibility")
	public Result<DisposalEligibilityResult> checkEligibility(@RequestBody EligibilityCheckRequest request) {
		Result<DisposalEligibilityResult> result = new Result<>();
		try {
			DisposalEligibilityResult eligibilityResult = eligibilityService.checkDisposalEligibility(
					request.getAssetId(), request.getDisposalMethodId());
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(eligibilityResult);
			result.setMessage(eligibilityResult.isEligible() ? "Asset is eligible for disposal"
					: "Asset is not eligible: " + eligibilityResult.getReason());
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error checking eligibility: " + e.getMessage());
		}
		return result;
	}

	// Inner class for request body
	public static class EligibilityCheckRequest {
		private String assetId;
		private String disposalMethodId;

		public String getAssetId() {
			return assetId;
		}

		public void setAssetId(String assetId) {
			this.assetId = assetId;
		}

		public String getDisposalMethodId() {
			return disposalMethodId;
		}

		public void setDisposalMethodId(String disposalMethodId) {
			this.disposalMethodId = disposalMethodId;
		}
	}

}
