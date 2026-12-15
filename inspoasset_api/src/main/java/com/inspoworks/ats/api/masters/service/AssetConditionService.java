package com.inspoworks.ats.api.masters.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.AssetCondition;
import com.inspoworks.ats.api.masters.repository.AssetConditionRepository;

@Service
public class AssetConditionService implements BaseService<AssetCondition, String> {

	@Autowired
	private AssetConditionRepository repository;

	@Override
	public List<AssetCondition> findAll() {
		return repository.findAll();
	}

	@Override
	public AssetCondition findById(String id) {
		return repository.findById(id).orElse(null);
	}

	@Override
	public Result<AssetCondition> create(AssetCondition condition) {
		Result<AssetCondition> result = new Result<>();

		try {
			// If this is marked as current, mark all previous conditions as not current
			if (condition.getIsCurrent() != null && condition.getIsCurrent()) {
				List<AssetCondition> existingConditions = repository.findByAssetId(condition.getAssetId());
				for (AssetCondition existing : existingConditions) {
					if (existing.getIsCurrent() != null && existing.getIsCurrent()) {
						existing.setIsCurrent(false);
						repository.save(existing);
					}
				}
			}

			condition.setConditionId(CommonUtil.getID("ACO", repository.count()));
			repository.save(condition);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(condition);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error creating condition assessment: " + e.getMessage());
		}

		return result;
	}

	@Override
	public Result<AssetCondition> update(AssetCondition condition) {
		Result<AssetCondition> result = new Result<AssetCondition>();

		try {
			// If this is marked as current, mark all previous conditions as not current
			if (condition.getIsCurrent() != null && condition.getIsCurrent()) {
				List<AssetCondition> existingConditions = repository.findByAssetId(condition.getAssetId());
				for (AssetCondition existing : existingConditions) {
					if (existing.getIsCurrent() != null && existing.getIsCurrent()
							&& !existing.getConditionId().equals(condition.getConditionId())) {
						existing.setIsCurrent(false);
						repository.save(existing);
					}
				}
			}

			repository.save(condition);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(condition);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating condition assessment: " + e.getMessage());
		}

		return result;
	}

	@Override
	public Result<AssetCondition> delete(String id) {
		Result<AssetCondition> result = new Result<AssetCondition>();

		try {
			AssetCondition condition = repository.findById(id).orElse(null);
			if (condition != null) {
				repository.deleteById(id);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.SUCCESS_MESSAGE);
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Condition assessment not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error deleting condition assessment: " + e.getMessage());
		}

		return result;
	}

	public AssetCondition getCurrentCondition(String assetId) {
		return repository.findByAssetIdAndIsCurrent(assetId, true);
	}

	public List<AssetCondition> getConditionHistory(String assetId) {
		return repository.findByAssetIdOrderByConditionDateDesc(assetId);
	}

}
