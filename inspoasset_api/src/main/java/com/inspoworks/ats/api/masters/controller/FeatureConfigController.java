package com.inspoworks.ats.api.masters.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.OrganizationFeatureConfig;
import com.inspoworks.ats.api.masters.service.FeatureConfigService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class FeatureConfigController {

	@Autowired
	private FeatureConfigService service;

	@GetMapping("/featureConfig/org/{orgId}")
	public List<OrganizationFeatureConfig> getAllFeatureConfigs(@PathVariable String orgId) {
		return service.getAllFeatures(orgId);
	}

	@PostMapping("/featureConfig/enable")
	public Result<OrganizationFeatureConfig> enableFeature(@RequestBody EnableFeatureRequest request) {
		return service.enableFeature(request.getOrgId(), request.getFeatureCode(), request.getConfigJson());
	}

	@PostMapping("/featureConfig/disable")
	public Result<OrganizationFeatureConfig> disableFeature(@RequestBody DisableFeatureRequest request) {
		return service.disableFeature(request.getOrgId(), request.getFeatureCode());
	}

	@PostMapping("/featureConfig/applyPreset")
	public Result<Map<String, Boolean>> applyIndustryPreset(@RequestBody ApplyPresetRequest request) {
		return service.applyIndustryPreset(request.getOrgId(), request.getIndustry());
	}

	@GetMapping("/featureConfig/isEnabled/{orgId}/{featureCode}")
	public boolean isFeatureEnabled(@PathVariable String orgId, @PathVariable String featureCode) {
		return service.isFeatureEnabled(orgId, featureCode);
	}

	// Inner classes for request bodies
	public static class EnableFeatureRequest {
		private String orgId;
		private String featureCode;
		private String configJson;

		public String getOrgId() {
			return orgId;
		}

		public void setOrgId(String orgId) {
			this.orgId = orgId;
		}

		public String getFeatureCode() {
			return featureCode;
		}

		public void setFeatureCode(String featureCode) {
			this.featureCode = featureCode;
		}

		public String getConfigJson() {
			return configJson;
		}

		public void setConfigJson(String configJson) {
			this.configJson = configJson;
		}
	}

	public static class DisableFeatureRequest {
		private String orgId;
		private String featureCode;

		public String getOrgId() {
			return orgId;
		}

		public void setOrgId(String orgId) {
			this.orgId = orgId;
		}

		public String getFeatureCode() {
			return featureCode;
		}

		public void setFeatureCode(String featureCode) {
			this.featureCode = featureCode;
		}
	}

	public static class ApplyPresetRequest {
		private String orgId;
		private String industry;

		public String getOrgId() {
			return orgId;
		}

		public void setOrgId(String orgId) {
			this.orgId = orgId;
		}

		public String getIndustry() {
			return industry;
		}

		public void setIndustry(String industry) {
			this.industry = industry;
		}
	}

}
