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
import com.inspoworks.ats.api.masters.model.AssetOwnership;
import com.inspoworks.ats.api.masters.service.AssetOwnershipService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class AssetOwnershipController implements BaseCrudController<AssetOwnership, String> {

	@Autowired
	private AssetOwnershipService service;

	@GetMapping("/assetOwnership")
	@Override
	public Iterable<AssetOwnership> findAll() {
		return service.findAll();
	}

	@GetMapping("/assetOwnership/{id}")
	@Override
	public AssetOwnership findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/assetOwnership")
	public Result<AssetOwnership> changeOwnership(@RequestBody ChangeOwnershipRequest request) {
		return service.changeOwnership(request.getAssetId(), request.getOwnership());
	}

	@PutMapping("/assetOwnership")
	@Override
	public Result<AssetOwnership> update(@RequestBody AssetOwnership ownership) {
		return service.update(ownership);
	}

	@DeleteMapping("/assetOwnership/{ownershipId}")
	@Override
	public Result<AssetOwnership> delete(@PathVariable("ownershipId") String id) {
		return service.delete(id);
	}

	@GetMapping("/assetOwnership/asset/{assetId}")
	public List<AssetOwnership> getOwnershipHistory(@PathVariable String assetId) {
		return service.getOwnershipHistory(assetId);
	}

	@GetMapping("/assetOwnership/asset/{assetId}/current")
	public AssetOwnership getCurrentOwnership(@PathVariable String assetId) {
		return service.getCurrentOwnership(assetId);
	}

	@GetMapping("/assetOwnership/owner/{ownerId}")
	public List<AssetOwnership> getAssetsByOwner(@PathVariable String ownerId) {
		return service.getAssetsByOwner(ownerId);
	}

	@PutMapping("/assetOwnership/asset/{assetId}/legalStatus")
	public Result<AssetOwnership> updateLegalStatus(@PathVariable String assetId, @RequestBody UpdateLegalStatusRequest request) {
		return service.updateLegalStatus(assetId, request.getLegalStatus());
	}

	// Inner classes for request bodies
	public static class ChangeOwnershipRequest {
		private String assetId;
		private AssetOwnership ownership;

		public String getAssetId() {
			return assetId;
		}

		public void setAssetId(String assetId) {
			this.assetId = assetId;
		}

		public AssetOwnership getOwnership() {
			return ownership;
		}

		public void setOwnership(AssetOwnership ownership) {
			this.ownership = ownership;
		}
	}

	public static class UpdateLegalStatusRequest {
		private String legalStatus;

		public String getLegalStatus() {
			return legalStatus;
		}

		public void setLegalStatus(String legalStatus) {
			this.legalStatus = legalStatus;
		}
	}

	@Override
	public Result<AssetOwnership> create(AssetOwnership t) {
		// TODO Auto-generated method stub
		return null;
	}

}
