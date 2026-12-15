package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.AssetLifecycleStatus;
import com.inspoworks.ats.api.masters.service.AssetLifecycleStatusService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class AssetLifecycleStatusController implements BaseCrudController<AssetLifecycleStatus, String> {

	@Autowired
	private AssetLifecycleStatusService service;

	@GetMapping("/assetLifecycleStatus")
	@Override
	public Iterable<AssetLifecycleStatus> findAll() {
		return service.findAll();
	}

	@GetMapping("/assetLifecycleStatus/{id}")
	@Override
	public AssetLifecycleStatus findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/assetLifecycleStatus")
	public Result<AssetLifecycleStatus> changeStatus(@RequestBody ChangeStatusRequest request) {
		return service.changeLifecycleStatus(request.getAssetId(), request.getToStatus(), request.getReason(),
				request.getDocumentId());
	}

	@PutMapping("/assetLifecycleStatus")
	@Override
	public Result<AssetLifecycleStatus> update(@RequestBody AssetLifecycleStatus status) {
		return service.update(status);
	}

	@DeleteMapping("/assetLifecycleStatus/{id}")
	@Override
	public Result<AssetLifecycleStatus> delete(@PathVariable String id) {
		return service.delete(id);
	}

	@GetMapping("/assetLifecycleStatus/asset/{assetId}")
	public List<AssetLifecycleStatus> getStatusHistory(@PathVariable String assetId) {
		return service.getStatusHistory(assetId);
	}

	@GetMapping("/assetLifecycleStatus/asset/{assetId}/current")
	public String getCurrentStatus(@PathVariable String assetId) {
		return service.getCurrentStatus(assetId);
	}

	@GetMapping("/assetLifecycleStatus/status/{status}")
	public List<AssetLifecycleStatus> getAssetsByStatus(@PathVariable String status) {
		return service.findAll().stream()
				.filter(s -> status.equals(s.getToStatus()))
				.toList();
	}

	// Inner class for request body
	public static class ChangeStatusRequest {
		private String assetId;
		private String toStatus;
		private String reason;
		private String documentId;

		public String getAssetId() {
			return assetId;
		}

		public void setAssetId(String assetId) {
			this.assetId = assetId;
		}

		public String getToStatus() {
			return toStatus;
		}

		public void setToStatus(String toStatus) {
			this.toStatus = toStatus;
		}

		public String getReason() {
			return reason;
		}

		public void setReason(String reason) {
			this.reason = reason;
		}

		public String getDocumentId() {
			return documentId;
		}

		public void setDocumentId(String documentId) {
			this.documentId = documentId;
		}
	}

	@Override
	public Result<AssetLifecycleStatus> create(AssetLifecycleStatus t) {
		// TODO Auto-generated method stub
		return null;
	}

}
