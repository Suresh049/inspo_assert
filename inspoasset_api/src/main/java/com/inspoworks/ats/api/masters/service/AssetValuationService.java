package com.inspoworks.ats.api.masters.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.AssetValuation;
import com.inspoworks.ats.api.masters.repository.AssetValuationRepository;

@Service
public class AssetValuationService implements BaseService<AssetValuation, String> {

	@Autowired
	private AssetValuationRepository repository;

	@Override
	public List<AssetValuation> findAll() {
		return repository.findAll();
	}

	@Override
	public AssetValuation findById(String id) {
		return repository.findById(id).orElse(null);
	}

	@Override
	public Result<AssetValuation> create(AssetValuation valuation) {
		Result<AssetValuation> result = new Result<AssetValuation>();

		try {
			// Set default currency if not provided
			if (valuation.getCurrency() == null || valuation.getCurrency().isEmpty()) {
				valuation.setCurrency("USD");
			}

			// If this is marked as current, mark all previous valuations as not current
			if (valuation.getIsCurrent() != null && valuation.getIsCurrent()) {
				List<AssetValuation> existingValuations = repository.findByAssetId(valuation.getAssetId());
				for (AssetValuation existing : existingValuations) {
					if (existing.getIsCurrent() != null && existing.getIsCurrent()) {
						existing.setIsCurrent(false);
						repository.save(existing);
					}
				}
			}

			valuation.setValuationId(CommonUtil.getID("AVL", repository.count()));
			repository.save(valuation);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(valuation);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error creating valuation: " + e.getMessage());
		}

		return result;
	}

	@Override
	public Result<AssetValuation> update(AssetValuation valuation) {
		Result<AssetValuation> result = new Result<AssetValuation>();

		try {
			// If this is marked as current, mark all previous valuations as not current
			if (valuation.getIsCurrent() != null && valuation.getIsCurrent()) {
				List<AssetValuation> existingValuations = repository.findByAssetId(valuation.getAssetId());
				for (AssetValuation existing : existingValuations) {
					if (existing.getIsCurrent() != null && existing.getIsCurrent()
							&& !existing.getValuationId().equals(valuation.getValuationId())) {
						existing.setIsCurrent(false);
						repository.save(existing);
					}
				}
			}

			repository.save(valuation);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(valuation);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating valuation: " + e.getMessage());
		}

		return result;
	}

	@Override
	public Result<AssetValuation> delete(String id) {
		Result<AssetValuation> result = new Result<AssetValuation>();

		try {
			AssetValuation valuation = repository.findById(id).orElse(null);
			if (valuation != null) {
				repository.deleteById(id);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.SUCCESS_MESSAGE);
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Valuation not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error deleting valuation: " + e.getMessage());
		}

		return result;
	}

	public AssetValuation getCurrentValuation(String assetId) {
		return repository.findByAssetIdAndIsCurrent(assetId, true);
	}

	public List<AssetValuation> getValuationHistory(String assetId) {
		return repository.findByAssetIdOrderByValuationDateDesc(assetId);
	}

	public List<AssetValuation> getValuationByType(String assetId, String valuationType) {
		return repository.findByAssetIdAndValuationType(assetId, valuationType);
	}

}
