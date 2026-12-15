package com.inspoworks.ats.api.quality.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.QualityCheckingResponse;
import com.inspoworks.ats.api.quality.StockTransferLog;
import com.inspoworks.ats.api.quality.service.GrNumberDetailDto;
import com.inspoworks.ats.api.quality.service.QCSummaryResponse;
import com.inspoworks.ats.api.quality.service.QualityCheckingResponseService;
import com.inspoworks.ats.api.quantity.model.GrnList;
import com.inspoworks.ats.api.quantity.model.QualityInspectionSummary;
import org.springframework.http.MediaType;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/rest/api/v1/quality-checking-response")
public class QualityCheckingResponseController {

	@Autowired
	private QualityCheckingResponseService service;

	@GetMapping
	public ResponseEntity<List<QualityCheckingResponse>> getAll() {
		return ResponseEntity.ok(service.getAll());
	}

	@GetMapping("/{id}")
	public ResponseEntity<QualityCheckingResponse> getById(@PathVariable Integer id) {
		return service.getById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
	}

	// @PostMapping
	// public Result<QualityCheckingResponse> create(@RequestBody
	// QualityCheckingResponse req) {
	// return service.create(req);
	// }

	// @PutMapping("/{id}")
	// public Result<QualityCheckingResponse> update(@PathVariable Integer id,
	// @RequestBody QualityCheckingResponse req) {
	// return service.update(id, req);
	// }

	@PostMapping(value = "/UploadInspection", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseBody
	public Result<QualityCheckingResponse> create(@RequestPart("data") String requestJson,
			@RequestPart(value = "files", required = false) List<MultipartFile> files) {
		try {
			ObjectMapper mapper = new ObjectMapper();
			QualityCheckingResponse req = mapper.readValue(requestJson, QualityCheckingResponse.class);
			return service.create(req);
		} catch (Exception e) {
			e.getStackTrace();
			throw new RuntimeException(e);
		}
	}

	@PutMapping(value = "/UploadInspection/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseBody
	public Result<QualityCheckingResponse> update(@PathVariable Integer id, @RequestPart("data") String requestJson) {
		try {
			ObjectMapper mapper = new ObjectMapper();
			QualityCheckingResponse req = mapper.readValue(requestJson, QualityCheckingResponse.class);
			return service.update(id, req);
		} catch (Exception e) {
			e.getStackTrace();
			throw new RuntimeException(e);
		}
	}

	@DeleteMapping("/{id}")
	public Result<QualityCheckingResponse> delete(@PathVariable Integer id) {
		return service.delete(id);
	}

	@PostMapping("/page")
	public ResponseEntity<Page<QualityCheckingResponse>> pageData(@RequestBody PageRequestData p) {
		return ResponseEntity.ok(service.pageData(p));
	}

	@GetMapping("/count")
	public QualityInspectionSummary count() {
		return service.count();
	}

	@GetMapping("/grn-numbers/{docType}")
	public List<String> findAllGrns(@PathVariable String docType) {
		return service.findAllGrns(docType);
	}

	@GetMapping("/doc-number")
	public String getDocNumber() {
		return service.getDocNumber();
	}

	@GetMapping("/gr-numbers")
	public ResponseEntity<List<String>> getAllGrNumbers() {
		return ResponseEntity.ok(service.getAllGrNumbers());
	}

	@GetMapping("/by-gr-number/{grNumber}")
	public ResponseEntity<List<GrNumberDetailDto>> getByGrNumber(@PathVariable String grNumber) {
		return ResponseEntity.ok(service.getDetailByGrNumber(grNumber));
	}

	@GetMapping("/qc-summary")
	public ResponseEntity<QCSummaryResponse> getQCSummary() {
		return ResponseEntity.ok(service.getQCSummary());
	}

	@GetMapping("/qc/transfer/{docEntry}")
	public Result<List<StockTransferLog>> qcTransfer(@PathVariable Integer docEntry) {
		return service.qcTransfer(docEntry);
	}

//	@PostMapping("/export")
//	public List<QualityCheckingResponse> exportData(@RequestBody PageRequestData p) {
//		return service.exportData(p);
//	}

	@PostMapping("/export")
	public ResponseEntity<byte[]> exportInspections(@RequestBody PageRequestData req) {
		return service.exportData(req);
	}

	@GetMapping("/qc/transfer/log")
	public Result<List<StockTransferLog>> getAllStockApiLogs() {
		return service.getAllStockApiLogs();
	}

	@DeleteMapping("/delete/file/{fileId}")
	public Result<?> deleteUploadFile(@PathVariable String fileId) {
		return service.deleteUploadFile(fileId);
	}
}