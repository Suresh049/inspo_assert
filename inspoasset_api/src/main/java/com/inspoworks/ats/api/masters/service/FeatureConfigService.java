package com.inspoworks.ats.api.masters.service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.IndustryFeaturePreset;
import com.inspoworks.ats.api.masters.model.OrganizationFeatureConfig;
import com.inspoworks.ats.api.masters.repository.IndustryFeaturePresetRepository;
import com.inspoworks.ats.api.masters.repository.OrganizationFeatureConfigRepository;

@Service
public class FeatureConfigService {

	@Autowired
	private OrganizationFeatureConfigRepository configRepository;

	@Autowired
	private IndustryFeaturePresetRepository presetRepository;

	public OrganizationFeatureConfig getFeatureConfig(String orgId, String featureCode) {
		Optional<OrganizationFeatureConfig> config = configRepository.findByOrgIdAndFeatureCode(orgId, featureCode);
		return config.orElse(null);
	}

	public Result<OrganizationFeatureConfig> enableFeature(String orgId, String featureCode, String configJson) {
		Result<OrganizationFeatureConfig> result = new Result<OrganizationFeatureConfig>();

		try {
			Optional<OrganizationFeatureConfig> existing = configRepository.findByOrgIdAndFeatureCode(orgId, featureCode);
			OrganizationFeatureConfig config;

			if (existing.isPresent()) {
				config = existing.get();
			} else {
				config = new OrganizationFeatureConfig();
				config.setConfigId(CommonUtil.getID());
				config.setOrgId(orgId);
				config.setFeatureCode(featureCode);
			}

			config.setIsEnabled(true);
			config.setConfigJson(configJson);
			config.setEnabledBy(getCurrentUserId());
			config.setEnabledDate(new Date());

			configRepository.save(config);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(config);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error enabling feature: " + e.getMessage());
		}

		return result;
	}

	public Result<OrganizationFeatureConfig> disableFeature(String orgId, String featureCode) {
		Result<OrganizationFeatureConfig> result = new Result<OrganizationFeatureConfig>();

		try {
			Optional<OrganizationFeatureConfig> existing = configRepository.findByOrgIdAndFeatureCode(orgId, featureCode);
			if (existing.isPresent()) {
				OrganizationFeatureConfig config = existing.get();
				config.setIsEnabled(false);
				configRepository.save(config);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(config);
				result.setMessage(StringIteration.SUCCESS_MESSAGE);
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Feature configuration not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error disabling feature: " + e.getMessage());
		}

		return result;
	}

	public Result<Map<String, Boolean>> applyIndustryPreset(String orgId, String industry) {
		Result<Map<String, Boolean>> result = new Result<Map<String, Boolean>>();

		try {
			Optional<IndustryFeaturePreset> presetOpt = presetRepository.findByIndustry(industry);
			if (!presetOpt.isPresent()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Industry preset not found: " + industry);
				return result;
			}

			IndustryFeaturePreset preset = presetOpt.get();
			Map<String, Boolean> featureMap = parseFeatureConfigJson(preset.getFeatureConfigJson());

			for (Map.Entry<String, Boolean> entry : featureMap.entrySet()) {
				String featureCode = entry.getKey();
				Boolean enabled = entry.getValue();

				Optional<OrganizationFeatureConfig> existing = configRepository.findByOrgIdAndFeatureCode(orgId, featureCode);
				OrganizationFeatureConfig config;

				if (existing.isPresent()) {
					config = existing.get();
				} else {
					config = new OrganizationFeatureConfig();
					config.setConfigId(CommonUtil.getID());
					config.setOrgId(orgId);
					config.setFeatureCode(featureCode);
				}

				config.setIsEnabled(enabled);
				config.setIndustry(industry);
				if (enabled) {
					config.setEnabledBy(getCurrentUserId());
					config.setEnabledDate(new Date());
				}

				configRepository.save(config);
			}

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(featureMap);
			result.setMessage("Industry preset applied successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error applying industry preset: " + e.getMessage());
		}

		return result;
	}

	public List<OrganizationFeatureConfig> getAllFeatures(String orgId) {
		return configRepository.findByOrgId(orgId);
	}

	public boolean isFeatureEnabled(String orgId, String featureCode) {
		Optional<OrganizationFeatureConfig> config = configRepository.findByOrgIdAndFeatureCode(orgId, featureCode);
		return config.isPresent() && config.get().getIsEnabled() != null && config.get().getIsEnabled();
	}

	private Map<String, Boolean> parseFeatureConfigJson(String json) {
		Map<String, Boolean> featureMap = new HashMap<>();
		if (json == null || json.isEmpty()) {
			return featureMap;
		}

		json = json.trim().replace("{", "").replace("}", "");
		String[] pairs = json.split(",");
		for (String pair : pairs) {
			String[] keyValue = pair.split(":");
			if (keyValue.length == 2) {
				String key = keyValue[0].trim().replace("\"", "");
				Boolean value = Boolean.parseBoolean(keyValue[1].trim());
				featureMap.put(key, value);
			}
		}

		return featureMap;
	}

	private String getCurrentUserId() {
		return "SYSTEM";
	}

}
