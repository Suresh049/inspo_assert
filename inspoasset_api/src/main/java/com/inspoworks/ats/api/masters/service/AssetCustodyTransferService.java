package com.inspoworks.ats.api.masters.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.AssetCustodyTransfer;
import com.inspoworks.ats.api.masters.repository.AssetCustodyTransferRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;

@Service
public class AssetCustodyTransferService implements BaseService<AssetCustodyTransfer, String> {

	@Autowired
	private AssetCustodyTransferRepository repository;

	@Autowired
	private AssetRepository assetRepository;

	@Override
	public List<AssetCustodyTransfer> findAll() {
		return repository.findAll();
	}

	@Override
	public AssetCustodyTransfer findById(String id) {
		return repository.findById(id).orElse(null);
	}

	@Override
	public Result<AssetCustodyTransfer> create(AssetCustodyTransfer transfer) {
		Result<AssetCustodyTransfer> result = new Result<AssetCustodyTransfer>();

		try {
			// Validate transfer (from and to must be different)
			if (transfer.getFromCustodian() != null && transfer.getToCustodian() != null
					&& transfer.getFromCustodian().equals(transfer.getToCustodian())) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("From and To custodian cannot be the same");
				return result;
			}

			transfer.setTransferId(CommonUtil.getID("ACT", repository.count()));
			repository.save(transfer);

			// Update asset location/assignedTo automatically
			Asset asset = assetRepository.findById(transfer.getAssetId()).orElse(null);
			if (asset != null) {
				if (transfer.getLocationTo() != null) {
					// Update location fields based on locationTo format
					// Assuming locationTo contains site/building/room information
					// This can be enhanced based on actual location structure
				}
				if (transfer.getToCustodian() != null) {
					asset.setAssignedTo(transfer.getToCustodian());
				}
				assetRepository.save(asset);
			}

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(transfer);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error recording custody transfer: " + e.getMessage());
		}

		return result;
	}

	@Override
	public Result<AssetCustodyTransfer> update(AssetCustodyTransfer transfer) {
		Result<AssetCustodyTransfer> result = new Result<AssetCustodyTransfer>();

		try {
			repository.save(transfer);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(transfer);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating custody transfer: " + e.getMessage());
		}

		return result;
	}

	@Override
	public Result<AssetCustodyTransfer> delete(String id) {
		Result<AssetCustodyTransfer> result = new Result<AssetCustodyTransfer>();

		try {
			AssetCustodyTransfer transfer = repository.findById(id).orElse(null);
			if (transfer != null) {
				repository.deleteById(id);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.SUCCESS_MESSAGE);
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Custody transfer not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error deleting custody transfer: " + e.getMessage());
		}

		return result;
	}

	public List<AssetCustodyTransfer> getCustodyHistory(String assetId) {
		return repository.findByAssetIdOrderByTransferDateDesc(assetId);
	}

	public AssetCustodyTransfer getCurrentCustodian(String assetId) {
		List<AssetCustodyTransfer> transfers = repository.findByAssetIdOrderByTransferDateDesc(assetId);
		return transfers.isEmpty() ? null : transfers.get(0);
	}

	public List<AssetCustodyTransfer> getCustodyChain(String assetId) {
		return repository.findByAssetIdOrderByTransferDateDesc(assetId);
	}

}
