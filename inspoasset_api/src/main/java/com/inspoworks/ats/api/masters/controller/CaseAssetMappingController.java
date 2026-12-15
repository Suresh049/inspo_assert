package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.CaseAssetMapping;
import com.inspoworks.ats.api.masters.service.CaseAssetMappingService;

@RestController
@RequestMapping("/rest/api/v1")
public class CaseAssetMappingController {

	@Autowired
	private CaseAssetMappingService caseAssetMappingService;

	@PostMapping("/caseAssetMapping")
	public Result<CaseAssetMapping> linkAssetToCase(@RequestBody CaseAssetMappingRequest request) {
		return caseAssetMappingService.linkAssetToCase(
			request.getCaseId(),
			request.getAssetId(),
			request.getLinkReason(),
			request.getStatus()
		);
	}

	@PutMapping("/caseAssetMapping/{mappingId}")
	public Result<CaseAssetMapping> updateMapping(
		@PathVariable String mappingId,
		@RequestParam(required = false) String status,
		@RequestParam(required = false) String linkReason
	) {
		return caseAssetMappingService.updateMapping(mappingId, status, linkReason);
	}

	@DeleteMapping("/caseAssetMapping/{mappingId}")
	public Result<CaseAssetMapping> unlinkAsset(@PathVariable String mappingId) {
		return caseAssetMappingService.unlinkAsset(mappingId);
	}

	@GetMapping("/caseAssetMapping/case/{caseId}")
	public List<CaseAssetMapping> getAssetsByCaseId(@PathVariable String caseId) {
		return caseAssetMappingService.getAssetsByCaseId(caseId);
	}

	@GetMapping("/caseAssetMapping/asset/{assetId}")
	public List<CaseAssetMapping> getCasesByAssetId(@PathVariable String assetId) {
		return caseAssetMappingService.getCasesByAssetId(assetId);
	}

	@GetMapping("/caseAssetMapping/case/{caseId}/status")
	public List<CaseAssetMapping> getAssetsByCaseIdAndStatus(
		@PathVariable String caseId,
		@RequestParam String status
	) {
		return caseAssetMappingService.getAssetsByCaseIdAndStatus(caseId, status);
	}

	// Inner class for request body
	public static class CaseAssetMappingRequest {
		private String caseId;
		private String assetId;
		private String linkReason;
		private String status;

		public String getCaseId() {
			return caseId;
		}

		public void setCaseId(String caseId) {
			this.caseId = caseId;
		}

		public String getAssetId() {
			return assetId;
		}

		public void setAssetId(String assetId) {
			this.assetId = assetId;
		}

		public String getLinkReason() {
			return linkReason;
		}

		public void setLinkReason(String linkReason) {
			this.linkReason = linkReason;
		}

		public String getStatus() {
			return status;
		}

		public void setStatus(String status) {
			this.status = status;
		}
	}

}
