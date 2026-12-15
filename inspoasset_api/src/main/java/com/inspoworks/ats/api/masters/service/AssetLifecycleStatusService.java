package com.inspoworks.ats.api.masters.service;

import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.AssetLifecycleStatus;
import com.inspoworks.ats.api.masters.repository.AssetLifecycleStatusRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;

@Service
public class AssetLifecycleStatusService implements BaseService<AssetLifecycleStatus, String> {

	@Autowired
	private AssetLifecycleStatusRepository repository;

	@Autowired
	private AssetRepository assetRepository;

	@Override
	public List<AssetLifecycleStatus> findAll() {
		return repository.findAll();
	}

	@Override
	public AssetLifecycleStatus findById(String id) {
		return repository.findById(id).orElse(null);
	}

	@Override
	public Result<AssetLifecycleStatus> create(AssetLifecycleStatus status) {
		Result<AssetLifecycleStatus> result = new Result<AssetLifecycleStatus>();

		try {
			status.setStatusHistoryId(CommonUtil.getID("ALS", repository.count()));
			status.setStatusChangeDate(new Date());
			repository.save(status);

			// Update asset lifecycle status
			Asset asset = assetRepository.findById(status.getAssetId()).orElse(null);
			if (asset != null) {
				asset.setLifecycleStatus(status.getToStatus());
				// Update specific date fields based on status
				if ("SEIZED".equals(status.getToStatus())) {
					asset.setSeizedDate(new Date());
				} else if ("FORFEITED".equals(status.getToStatus())) {
					asset.setForfeitedDate(new Date());
				} else if ("DISPOSAL_APPROVED".equals(status.getToStatus())) {
					asset.setDisposalApprovedDate(new Date());
				} else if ("DISPOSED".equals(status.getToStatus())) {
					asset.setDisposedDate(new Date());
				}
				asset.setLifecycleStatusNotes(status.getChangeReason());
				assetRepository.save(asset);
			}

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(status);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error changing lifecycle status: " + e.getMessage());
		}

		return result;
	}

	@Override
	public Result<AssetLifecycleStatus> update(AssetLifecycleStatus status) {
		Result<AssetLifecycleStatus> result = new Result<AssetLifecycleStatus>();

		try {
			repository.save(status);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(status);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating lifecycle status: " + e.getMessage());
		}

		return result;
	}

	@Override
	public Result<AssetLifecycleStatus> delete(String id) {
		Result<AssetLifecycleStatus> result = new Result<AssetLifecycleStatus>();

		try {
			AssetLifecycleStatus status = repository.findById(id).orElse(null);
			if (status != null) {
				repository.deleteById(id);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.SUCCESS_MESSAGE);
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Lifecycle status not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error deleting lifecycle status: " + e.getMessage());
		}

		return result;
	}

	public Result<AssetLifecycleStatus> changeLifecycleStatus(String assetId, String newStatus, String reason,
			String documentId) {
		Result<AssetLifecycleStatus> result = new Result<AssetLifecycleStatus>();

		try {
			Asset asset = assetRepository.findById(assetId).orElse(null);
			if (asset == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Asset not found");
				return result;
			}

			String currentStatus = asset.getLifecycleStatus();
			if (currentStatus == null) {
				currentStatus = "ACTIVE";
			}

			// Validate status transition
			if (!validateStatusTransition(currentStatus, newStatus)) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Invalid status transition from " + currentStatus + " to " + newStatus);
				return result;
			}

			AssetLifecycleStatus statusHistory = new AssetLifecycleStatus();
			statusHistory.setStatusHistoryId(CommonUtil.getID());
			statusHistory.setAssetId(assetId);
			statusHistory.setFromStatus(currentStatus);
			statusHistory.setToStatus(newStatus);
			statusHistory.setStatusChangeDate(new Date());
			statusHistory.setChangeReason(reason);
			statusHistory.setSupportingDocumentId(documentId);
			statusHistory.setChangedBy(getCurrentUserId());

			return create(statusHistory);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error changing lifecycle status: " + e.getMessage());
			return result;
		}
	}

	public List<AssetLifecycleStatus> getStatusHistory(String assetId) {
		return repository.findByAssetIdOrderByStatusChangeDateDesc(assetId);
	}

	public String getCurrentStatus(String assetId) {
		Asset asset = assetRepository.findById(assetId).orElse(null);
		if (asset != null) {
			return asset.getLifecycleStatus() != null ? asset.getLifecycleStatus() : "ACTIVE";
		}
		return null;
	}

	public boolean validateStatusTransition(String fromStatus, String toStatus) {
		// Basic validation rules - can be enhanced with dynamic rules later
		if (fromStatus == null) {
			fromStatus = "ACTIVE";
		}

		// ACTIVE → SEIZED (allowed)
		if ("ACTIVE".equals(fromStatus) && "SEIZED".equals(toStatus)) {
			return true;
		}
		// SEIZED → FORFEITED (allowed)
		if ("SEIZED".equals(fromStatus) && "FORFEITED".equals(toStatus)) {
			return true;
		}
		// SEIZED → ACTIVE (if released)
		if ("SEIZED".equals(fromStatus) && "ACTIVE".equals(toStatus)) {
			return true;
		}
		// FORFEITED → DISPOSAL_APPROVED (allowed)
		if ("FORFEITED".equals(fromStatus) && "DISPOSAL_APPROVED".equals(toStatus)) {
			return true;
		}
		// DISPOSAL_APPROVED → DISPOSED (allowed)
		if ("DISPOSAL_APPROVED".equals(fromStatus) && "DISPOSED".equals(toStatus)) {
			return true;
		}
		// DISPOSED → (no transitions allowed)
		if ("DISPOSED".equals(fromStatus)) {
			return false;
		}

		return false;
	}

	private String getCurrentUserId() {
		// TODO: Get current user from security context
		return "SYSTEM";
	}

}
