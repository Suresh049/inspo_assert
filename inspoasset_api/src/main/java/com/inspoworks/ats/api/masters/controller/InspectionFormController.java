package com.inspoworks.ats.api.masters.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.InspectionForm;
import com.inspoworks.ats.api.masters.model.InspectionFormItem;
import com.inspoworks.ats.api.masters.service.InspectionFormService;
import org.springframework.data.domain.Page;


@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class InspectionFormController {

	@Autowired
	private InspectionFormService inspectionFormService;

	@GetMapping("/inspection-forms")
	public List<InspectionForm> findAll(
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String name) {
		return inspectionFormService.findAll(status, name);
	}

		@GetMapping("/inspection-forms/active")
	public List<InspectionForm> findAllActive() {
		return inspectionFormService.findAllActive();
	}
	@GetMapping("/inspection-form/{formId}")
	public InspectionForm findById(@PathVariable String formId) {
		return inspectionFormService.findById(formId);
	}

	@PostMapping("/inspection-form")
	public Result<InspectionForm> create(@RequestBody InspectionForm form) {
		return inspectionFormService.create(form);
	}

	@PutMapping("/inspection-form")
	public Result<InspectionForm> update(@RequestBody InspectionForm form) {
		return inspectionFormService.update(form);
	}

	@DeleteMapping("/inspection-form/{formId}")
	public Result<InspectionForm> delete(@PathVariable String formId) {
		return inspectionFormService.delete(formId);
	}

	@PatchMapping("/inspection-form/{formId}/toggle-status")
	public Result<InspectionForm> toggleStatus(@PathVariable String formId) {
		return inspectionFormService.toggleStatus(formId);
	}
	@GetMapping("/inspection-form/{formId}/items")
	public List<InspectionFormItem> getFormItems(@PathVariable String formId) {
		return inspectionFormService.getFormItems(formId);
	}

	@PutMapping("/inspection-form/{formId}/items")
	public Result<List<InspectionFormItem>> saveFormItems(@PathVariable String formId, @RequestBody Map<String, Object> body) {
		return inspectionFormService.saveFormItems(formId, body);
	}

	@PostMapping("/inspection-form/page")
	public Page<InspectionForm> inspectionFormPagination(@RequestBody PageRequestData t) {
		return inspectionFormService.inspectionFormPagination(t);
	}
	@GetMapping("/inspection-form/by-asset/{assetId}")
public Result<List<InspectionForm>> getByAssetId(@PathVariable String assetId) {
    return inspectionFormService.getByAssetId(assetId);
}
}
