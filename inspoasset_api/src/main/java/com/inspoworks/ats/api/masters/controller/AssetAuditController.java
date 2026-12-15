package com.inspoworks.ats.api.masters.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.AssetAudit;
import com.inspoworks.ats.api.masters.model.Audit;
import com.inspoworks.ats.api.masters.service.AssetAuditService;
import com.inspoworks.ats.api.model.Asset;

@RestController
public class AssetAuditController implements BaseCrudController<AssetAudit, String>{

	@Autowired
	private AssetAuditService assetAuditService;
	
	@GetMapping("/assetAudits")
	@Override
	public Iterable<AssetAudit> findAll() {
		return assetAuditService.findAll();
	}

	@GetMapping("/assetAudit/{id}")
	@Override
	public AssetAudit findById(@PathVariable String id) {
		return assetAuditService.findById(id);
	}
	
	@PostMapping("/assetAudit")
	@Override
	public Result<AssetAudit> create(@RequestBody AssetAudit t) {
		return assetAuditService.create(t);
	}

	@PutMapping("/assetAudit")
	@Override
	public Result<AssetAudit> update(@RequestBody AssetAudit t) {
		return assetAuditService.update(t);
	}
	
	@PostMapping("/cancelAudit")
	public Result<AssetAudit> cancelAudit(@RequestBody AssetAudit t) {
		return assetAuditService.cancelAudit(t);
	}

	@DeleteMapping("/assetAudit/{id}")
	@Override
	public Result<AssetAudit> delete(@PathVariable String id) {
		return assetAuditService.delete(id);
	}

	@GetMapping("/audit/{auditId}")
	public List<Audit> findByAudit(@PathVariable String auditId) {
		return assetAuditService.findByAudit(auditId);
	}
	
	@PutMapping("/auditing")
	public Result<Audit> updateByAuditStatus(@RequestBody Audit auditId) {
		return assetAuditService.updateByAuditStatus(auditId);
	}
	
	@GetMapping("/auditList/{assetId}")
	public List<AssetAudit> findByAuditList(@PathVariable String assetId) {
		return assetAuditService.findByAuditList(assetId);
	}
	
	@GetMapping("/assetAuditData/{assetId}/{auditId}")
	public Result<Asset> findAssetAuditData(@PathVariable String assetId , @PathVariable String auditId) {
		return assetAuditService.findAssetAuditData(assetId , auditId);
	}

	/**
	 * Create one inspection per asset in the audit scope (formId, scheduledDate, inspectorId in body).
	 */
	@PostMapping("/assetAudit/{auditId}/inspections")
	public Result<List<String>> createInspectionsForAudit(@PathVariable String auditId, @RequestBody Map<String, Object> body) {
		String formId = body != null && body.get("formId") != null ? body.get("formId").toString() : null;
		String scheduledDate = body != null && body.get("scheduledDate") != null ? body.get("scheduledDate").toString() : null;
		String inspectorId = body != null && body.get("inspectorId") != null ? body.get("inspectorId").toString() : null;
		return assetAuditService.createInspectionsForAudit(auditId, formId, scheduledDate, inspectorId);
	}
	
	// @PostMapping("/audit/page")
	// public Page<Audit> auditPagination(@RequestBody PageRequestData t) {

	// 	return assetAuditService.auditPagination(t);
	// }

	@PostMapping("/audit/page")
public Page<AssetAudit> assetAuditPagination(@RequestBody PageRequestData t) {
    return assetAuditService.assetAuditPagination(t);
}

}
	
