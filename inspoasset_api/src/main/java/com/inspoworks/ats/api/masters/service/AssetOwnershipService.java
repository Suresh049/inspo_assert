package com.inspoworks.ats.api.masters.service;

import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.AssetOwnership;
import com.inspoworks.ats.api.masters.repository.AssetOwnershipRepository;

@Service
public class AssetOwnershipService implements BaseService<AssetOwnership, String> {

	@Autowired
	private AssetOwnershipRepository repository;

	@Override
	public List<AssetOwnership> findAll() {
		return repository.findAll();
	}

	@Override
	public AssetOwnership findById(String id) {
		return repository.findById(id).orElse(null);
	}

	@Override
	public Result<AssetOwnership> create(AssetOwnership ownership) {
		Result<AssetOwnership> result = new Result<AssetOwnership>();

		try {
			// If this is marked as current, mark all previous ownerships as not current
			if (ownership.getIsCurrent() != null && ownership.getIsCurrent()) {
				List<AssetOwnership> existingOwnerships = repository.findByAssetIdOrderByOwnershipStartDateDesc(ownership.getAssetId());
				for (AssetOwnership existing : existingOwnerships) {
					if (existing.getIsCurrent() != null && existing.getIsCurrent()) {
						existing.setIsCurrent(false);
						existing.setOwnershipEndDate(new Date());
						repository.save(existing);
					}
				}
			}

			ownership.setOwnershipId(CommonUtil.getID("AOS", repository.count()));
			if (ownership.getOwnershipStartDate() == null) {
				ownership.setOwnershipStartDate(new Date());
			}
			repository.save(ownership);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(ownership);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error creating ownership: " + e.getMessage());
		}

		return result;
	}

	@Override
	public Result<AssetOwnership> update(AssetOwnership ownership) {
		Result<AssetOwnership> result = new Result<AssetOwnership>();

		try {
			// If this is marked as current, mark all previous ownerships as not current
			if (ownership.getIsCurrent() != null && ownership.getIsCurrent()) {
				List<AssetOwnership> existingOwnerships = repository.findByAssetIdOrderByOwnershipStartDateDesc(ownership.getAssetId());
				for (AssetOwnership existing : existingOwnerships) {
					if (existing.getIsCurrent() != null && existing.getIsCurrent()
							&& !existing.getOwnershipId().equals(ownership.getOwnershipId())) {
						existing.setIsCurrent(false);
						existing.setOwnershipEndDate(new Date());
						repository.save(existing);
					}
				}
			}

			repository.save(ownership);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(ownership);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating ownership: " + e.getMessage());
		}

		return result;
	}

	@Override
	public Result<AssetOwnership> delete(String id) {
		Result<AssetOwnership> result = new Result<AssetOwnership>();

		try {
			AssetOwnership ownership = repository.findById(id).orElse(null);
			if (ownership != null) {
				repository.deleteById(id);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.SUCCESS_MESSAGE);
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Ownership not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error deleting ownership: " + e.getMessage());
		}

		return result;
	}

	public Result<AssetOwnership> changeOwnership(String assetId, AssetOwnership newOwnership) {
		Result<AssetOwnership> result = new Result<AssetOwnership>();

		try {
			// Mark previous ownership as not current
			AssetOwnership currentOwnership = repository.findByAssetIdAndIsCurrent(assetId, true);
			if (currentOwnership != null) {
				currentOwnership.setIsCurrent(false);
				currentOwnership.setOwnershipEndDate(new Date());
				repository.save(currentOwnership);
			}

			// Create new ownership
			newOwnership.setAssetId(assetId);
			newOwnership.setIsCurrent(true);
			if (newOwnership.getOwnershipStartDate() == null) {
				newOwnership.setOwnershipStartDate(new Date());
			}

			return create(newOwnership);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error changing ownership: " + e.getMessage());
			return result;
		}
	}

	public List<AssetOwnership> getOwnershipHistory(String assetId) {
		return repository.findByAssetIdOrderByOwnershipStartDateDesc(assetId);
	}

	public AssetOwnership getCurrentOwnership(String assetId) {
		return repository.findByAssetIdAndIsCurrent(assetId, true);
	}

	public List<AssetOwnership> getAssetsByOwner(String ownerId) {
		return repository.findByOwnerId(ownerId);
	}

	public Result<AssetOwnership> updateLegalStatus(String assetId, String legalStatus) {
		Result<AssetOwnership> result = new Result<AssetOwnership>();

		try {
			AssetOwnership currentOwnership = repository.findByAssetIdAndIsCurrent(assetId, true);
			if (currentOwnership != null) {
				currentOwnership.setLegalStatus(legalStatus);
				repository.save(currentOwnership);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(currentOwnership);
				result.setMessage(StringIteration.SUCCESS_MESSAGE);
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Current ownership not found for asset");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating legal status: " + e.getMessage());
		}

		return result;
	}

}
