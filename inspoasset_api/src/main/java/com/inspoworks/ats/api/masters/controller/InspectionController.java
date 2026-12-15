package com.inspoworks.ats.api.masters.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.CreateInspectionFromIncidentRequest;
import com.inspoworks.ats.api.dto.IncidentWiseInspections;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.model.InspectionCompleteRequest;
import com.inspoworks.ats.api.masters.model.InspectionReportRequest;
import com.inspoworks.ats.api.masters.model.InspectionReportResponse;
import com.inspoworks.ats.api.masters.model.InspectionResponseWrapper;
import com.inspoworks.ats.api.masters.service.InspectionService;
import com.inspoworks.ats.api.model.Incident;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class InspectionController {

	@Autowired
	private InspectionService inspectionService;

	@GetMapping("/inspections")
	public List<Inspection> findWithFilters(@RequestParam(required = false) String formId,
			@RequestParam(required = false) String status, @RequestParam(required = false) String inspectorId,
			@RequestParam(required = false) String assetId, @RequestParam(required = false) String siteId,
			@RequestParam(required = false) String auditId, @RequestParam(required = false) String dateFrom,
			@RequestParam(required = false) String dateTo, @RequestParam(required = false) Boolean due) {
		return inspectionService.findWithFilters(formId, status, inspectorId, assetId, siteId, auditId, dateFrom,
				dateTo, due);
	}

	@GetMapping("/inspection/{inspectionId}")
	public Inspection findById(@PathVariable String inspectionId) {
		return inspectionService.findById(inspectionId);
	}

	@PostMapping("/inspection")
	public Result<Inspection> create(@RequestBody Inspection inspection) {
		return inspectionService.create(inspection);
	}

	@PostMapping("/inspection/draft")
	public Result<Inspection> draft(@RequestBody Inspection inspection) {
		return inspectionService.draft(inspection);
	}

	@PutMapping("/inspection")
	public Result<Inspection> update(@RequestBody Inspection inspection) {
		return inspectionService.update(inspection);
	}

	// @PutMapping("/inspection/{inspectionId}/complete")
	// public Result<Inspection> complete(@PathVariable String inspectionId) {
	// return inspectionService.complete(inspectionId);
	// }

	@PutMapping("/inspection/{inspectionId}/complete")
	public Result<Inspection> complete(@PathVariable String inspectionId,
			@RequestBody InspectionCompleteRequest request) {
		return inspectionService.complete(inspectionId, request);
	}

	@PutMapping("/inspection/{inspectionId}/inprogress")
	public Result<Inspection> inprogress(@PathVariable String inspectionId) {
		return inspectionService.inprogress(inspectionId);
	}

	@PutMapping("/inspection/{inspectionId}/submit")
	public Result<Inspection> submit(@PathVariable String inspectionId,
			@RequestBody(required = false) InspectionCompleteRequest request) {
		return inspectionService.submit(inspectionId, request);
	}

	@PutMapping("/inspection/{inspectionId}/cancel")
	public Result<Inspection> cancel(@PathVariable String inspectionId) {
		return inspectionService.cancel(inspectionId);
	}

	@DeleteMapping("/inspection/{inspectionId}")
	public Result<Inspection> delete(@PathVariable String inspectionId) {
		return inspectionService.delete(inspectionId);
	}

	// @GetMapping("/inspection/{inspectionId}/responses")
	// public List<InspectionResponse> getResponses(@PathVariable String
	// inspectionId) {
	// return inspectionService.getResponses(inspectionId);
	// }

	// @PutMapping("/inspection/{inspectionId}/responses")
	// public Result<List<InspectionResponse>> saveResponses(@PathVariable String
	// inspectionId, @RequestBody Map<String, Object> body) {
	// return inspectionService.saveResponses(inspectionId, body);
	// }
	@GetMapping("/inspection/{inspectionId}/responses")
	public InspectionResponseWrapper getResponses(@PathVariable String inspectionId) {
		return inspectionService.getResponses(inspectionId);
	}

	@PutMapping("/inspection/{inspectionId}/responses")
	public InspectionResponseWrapper saveResponses(@PathVariable String inspectionId,
			@RequestBody Map<String, Object> body) {
		return inspectionService.saveResponses(inspectionId, body);
	}

	@PostMapping("/inspection/page")
	public Page<Inspection> inspectionPagination(@RequestBody PageRequestData t) {

		return inspectionService.inspectionPagination(t);
	}

	@GetMapping("/inspection/report")
public ResponseEntity<InspectionReportResponse> inspectionReport(
        @RequestParam String frequency,
        @RequestParam String startDate,
        @RequestParam String endDate) {

    InspectionReportRequest req = new InspectionReportRequest();
    req.setFrequency(frequency);
    req.setStartDate(startDate);
    req.setEndDate(endDate);

    return ResponseEntity.ok(inspectionService.getInspectionReport(req));
}

@GetMapping("/dashboard/inspection")
public ResponseEntity<InspectionReportResponse> inspectionDashboard() {
    return ResponseEntity.ok(inspectionService.getInspectionDashboard());
}
//	@GetMapping("/incident/inspection/{inspectionId}")
//	public Result<Incident> findByInspectionId(@PathVariable String inspectionId) {
//		return inspectionService.findByInspectionId(inspectionId);
//	}

	@PostMapping("/inspection/from-incident")
	public Result<List<Inspection>> createFromIncident(@RequestBody CreateInspectionFromIncidentRequest request) {
		return inspectionService.createInspectionsFromIncident(request);
	}

	@PostMapping("/incident/inspection")
	public IncidentWiseInspections getInspection(@RequestBody PageRequestData t) {
		return inspectionService.getInspection(t);

	}

	@GetMapping("/inspection/asset/{assetId}")
	public List<Inspection> getInspectionsByAssetId(@PathVariable String assetId) {
		return inspectionService.getInspectionsByAssetId(assetId);
	}
}
