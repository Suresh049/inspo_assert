package com.inspoworks.ats.api.contoller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.IncidentPageResponse;

import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.IncidentCount;
import com.inspoworks.ats.api.masters.model.IncidentQuery;
import com.inspoworks.ats.api.masters.model.IncidentReportResponse;
import com.inspoworks.ats.api.model.Incident;
import com.inspoworks.ats.api.service.DashboardResponse;
import com.inspoworks.ats.api.service.IncidentReportRequest;
import com.inspoworks.ats.api.service.IncidentService;

@RestController()
@CrossOrigin
public class IncidentController implements BaseCrudController<Incident, String> {

	@Autowired(required = true)
	private IncidentService service;

	@Autowired
	private ObjectMapper objectMapper;

	@GetMapping(value = "/incidents")
	@Override
	public Iterable<Incident> findAll() {
		return service.findAll();
	}

	@GetMapping(value = "/incident/{id}")
	@Override
	public Incident findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping(value = "/incident")
	@Override
	@ResponseBody
	public Result<Incident> create(@RequestBody Incident t) {
		return service.create(t);
	}

	
	// @PostMapping(value = "/UploadIncident") 
	// @ResponseBody
	// public Result<Incident> uploadIncident(@RequestPart("incident") Incident t , @RequestPart("files") List<MultipartFile> files) {
	// 	return service.createTickets(t , files);
	// }
	// AFTER
@PostMapping(value = "/UploadIncident", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
@ResponseBody
public Result<Incident> uploadIncident(
        @RequestPart("incident") String incidentJson, 
        @RequestPart(value = "files", required = false) List<MultipartFile> files) {
    try {
        Incident t = objectMapper.readValue(incidentJson, Incident.class);
        return service.createTickets(t, files);
    } catch (Exception e) {
    	 throw new RuntimeException(e);
    }
}
	
	@PutMapping(value = "/incident")
	@Override
	@ResponseBody
	public Result<Incident> update(@RequestBody Incident t) {
		return service.update(t);
	}

	@DeleteMapping(value = "/incident/{id}")
	@Override
	public Result<Incident> delete(@PathVariable String id) {
		return service.delete(id);
	}
	
//	@GetMapping("/incident-list")
//	public List<Incident> getInciedent() {
//		return service.getInciedent();
//		
//	}
	
	@GetMapping("/incident-count")
	public IncidentCount getInciedentCount() {
		return service.getInciedentCount();
		
	}
	
	@PostMapping("/query")
	public Result<IncidentQuery> createIncidentQuery(@RequestBody IncidentQuery t) {
		return service.createIncidentQuery(t);
	}
	
	@GetMapping("/queries/{incidentId}")
	public List<IncidentQuery> getInciedentqueries(@PathVariable String incidentId) {
		return service.getInciedentqueries(incidentId);
		
	}
	
	@GetMapping(value = "/asset-incident/{assetId}")
	public List<Incident> findByAssetId(@PathVariable String assetId) {
		return service.findByAssetId(assetId);
	}

	// @PostMapping("/incident/page")
	// public Page<Incident> incidentPagination(@RequestBody PageRequestData t) {

	// 	return service.incidentPagination(t);
	// }

	@PostMapping("/incident/page")
public IncidentPageResponse incidentPagination(@RequestBody PageRequestData t) {
    return service.incidentPagination(t);
}

@GetMapping("/incident/report")
public ResponseEntity<IncidentReportResponse> incidentReport(
        @RequestParam(required = false) String incidentType,
        @RequestParam String frequency,
        @RequestParam String startDate,
        @RequestParam String endDate) {

    IncidentReportRequest req = new IncidentReportRequest();
    req.setIncidentType(incidentType);
    req.setFrequency(frequency);
    req.setStartDate(startDate);
    req.setEndDate(endDate);

    return ResponseEntity.ok(service.getIncidentReport(req));
}


@GetMapping("/dashboard/incident")
    public ResponseEntity<DashboardResponse> dashboardReport() {
        return ResponseEntity.ok(service.getDashboardReport());
    }
}
