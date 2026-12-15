package com.inspoworks.ats.api.masters.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.DisposalCertificate;
import com.inspoworks.ats.api.masters.model.DisposalRecord;
import com.inspoworks.ats.api.masters.service.DisposalRecordService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1/disposal")
public class DisposalRecordController {

	@Autowired
	private DisposalRecordService disposalRecordService;

	@PostMapping
	public Result<DisposalRecord> createDisposalRecord(@RequestBody DisposalRecord disposalRecord) {
		Result<DisposalRecord> result = new Result<>();
		try {
			DisposalRecord created = disposalRecordService.createDisposalRecord(disposalRecord);
			if (created != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(created);
				result.setMessage("Disposal record created successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to create disposal record");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error creating disposal record: " + e.getMessage());
		}
		return result;
	}

	@GetMapping
	public Result<List<DisposalRecord>> getAllDisposalRecords() {
		Result<List<DisposalRecord>> result = new Result<>();
		try {
			List<DisposalRecord> records = disposalRecordService.getAllDisposalRecords();
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(records);
			result.setMessage("Disposal records retrieved successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving disposal records: " + e.getMessage());
		}
		return result;
	}

	@GetMapping("/{disposalId}")
	public Result<DisposalRecord> getDisposalRecordById(@PathVariable String disposalId) {
		Result<DisposalRecord> result = new Result<>();
		try {
			DisposalRecord record = disposalRecordService.getDisposalRecordById(disposalId);
			if (record != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(record);
				result.setMessage("Disposal record retrieved successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Disposal record not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving disposal record: " + e.getMessage());
		}
		return result;
	}

	@GetMapping("/asset/{assetId}")
	public Result<List<DisposalRecord>> getAssetDisposalHistory(@PathVariable String assetId) {
		Result<List<DisposalRecord>> result = new Result<>();
		try {
			List<DisposalRecord> records = disposalRecordService.getAssetDisposalHistory(assetId);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(records);
			result.setMessage("Asset disposal history retrieved successfully");
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving asset disposal history: " + e.getMessage());
		}
		return result;
	}

	@PutMapping
	public Result<DisposalRecord> updateDisposalRecord(@RequestBody DisposalRecord disposalRecord) {
		Result<DisposalRecord> result = new Result<>();
		try {
			DisposalRecord updated = disposalRecordService.updateDisposalRecord(disposalRecord);
			if (updated != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(updated);
				result.setMessage("Disposal record updated successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to update disposal record");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating disposal record: " + e.getMessage());
		}
		return result;
	}

	@PutMapping("/{disposalId}/status")
	public Result<DisposalRecord> updateDisposalStatus(@PathVariable String disposalId,
			@RequestBody Map<String, String> request) {
		Result<DisposalRecord> result = new Result<>();
		try {
			String status = request.get("status");
			DisposalRecord updated = disposalRecordService.updateDisposalStatus(disposalId, status);
			if (updated != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(updated);
				result.setMessage("Disposal status updated successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to update disposal status");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error updating disposal status: " + e.getMessage());
		}
		return result;
	}

	@PostMapping("/{disposalId}/complete")
	public Result<DisposalRecord> completeDisposal(@PathVariable String disposalId) {
		Result<DisposalRecord> result = new Result<>();
		try {
			DisposalRecord completed = disposalRecordService.completeDisposal(disposalId);
			if (completed != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(completed);
				result.setMessage("Disposal completed successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to complete disposal");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error completing disposal: " + e.getMessage());
		}
		return result;
	}

	@PostMapping("/{disposalId}/outcome")
	public Result<DisposalRecord> recordDisposalOutcome(@PathVariable String disposalId,
			@RequestBody Map<String, Object> request) {
		Result<DisposalRecord> result = new Result<>();
		try {
			BigDecimal recoveredValue = null;
			if (request.get("recoveredValue") != null) {
				if (request.get("recoveredValue") instanceof Number) {
					recoveredValue = BigDecimal.valueOf(((Number) request.get("recoveredValue")).doubleValue());
				} else if (request.get("recoveredValue") instanceof String) {
					recoveredValue = new BigDecimal((String) request.get("recoveredValue"));
				}
			}
			String disposedTo = (String) request.get("disposedTo");
			String notes = (String) request.get("notes");

			DisposalRecord updated = disposalRecordService.recordDisposalOutcome(disposalId, recoveredValue, disposedTo,
					notes);
			if (updated != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(updated);
				result.setMessage("Disposal outcome recorded successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to record disposal outcome");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error recording disposal outcome: " + e.getMessage());
		}
		return result;
	}

	@PostMapping("/{disposalId}/certificate")
	public Result<DisposalCertificate> generateCertificate(@PathVariable String disposalId,
			@RequestBody Map<String, String> request) {
		Result<DisposalCertificate> result = new Result<>();
		try {
			String certificateType = request.get("certificateType");
			DisposalCertificate certificate = disposalRecordService.generateCertificate(disposalId, certificateType);
			if (certificate != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(certificate);
				result.setMessage("Certificate generated successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Failed to generate certificate");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error generating certificate: " + e.getMessage());
		}
		return result;
	}

	@GetMapping("/{disposalId}/certificate")
	public Result<DisposalCertificate> getCertificate(@PathVariable String disposalId) {
		Result<DisposalCertificate> result = new Result<>();
		try {
			DisposalCertificate certificate = disposalRecordService.getCertificate(disposalId);
			if (certificate != null) {
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setData(certificate);
				result.setMessage("Certificate retrieved successfully");
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Certificate not found");
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Error retrieving certificate: " + e.getMessage());
		}
		return result;
	}

}
