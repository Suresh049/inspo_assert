package com.inspoworks.ats.api.quality.controller;

import java.io.IOException;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.masters.dto.ComplaintCountDto;
import com.inspoworks.ats.api.masters.model.ComplaintAttachment;
import com.inspoworks.ats.api.quality.ComplaintDetails;
import com.inspoworks.ats.api.quality.Customer;
import com.inspoworks.ats.api.quality.CustomerDeliveryItem;
import com.inspoworks.ats.api.quality.ProductMaster;
import com.inspoworks.ats.api.quality.service.ComplaintDetailsService;
import com.inspoworks.ats.api.quality.service.ComplaintExportService;
import com.inspoworks.ats.api.quantity.model.DeliveryDto;
import com.inspoworks.ats.api.quantity.model.DeliveryItemDto;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * REST Controller for Complaint CRUD.
 *
 * Base URL : /api/complaint
 *
 * Endpoints: POST /api/UploadComplaint — create (multipart) POST
 * /api/UpdateComplaint — update (multipart) GET /api/complaint/{id} — get by id
 * POST /api/complaint/page — paginated list GET /api/complaint/count — KPI
 * counts DELETE /api/complaint/{id} — delete POST
 * /api/UploadComplaintAttachment — upload attachment DELETE
 * /api/complaint-attachment/{id} — delete attachment GET
 * /api/complaint-attachments/{complaintId} — list attachments
 */
@Slf4j
@RestController
@RequestMapping("/rest/api/v1/complaint")
@CrossOrigin(origins = "*")
public class ComplaintDetailsController {

	@Autowired
	private ComplaintDetailsService complaintService;
	@Autowired
	private ObjectMapper objectMapper;
	
	@Autowired
	private ComplaintExportService exportService;

	// ── CREATE ────────────────────────────────────────────────────────────

	@PostMapping(value = "/UploadComplaint", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public Result<ComplaintDetails> create(@RequestPart("complaint") String complaintJson) {
		Result<ComplaintDetails> result = new Result<ComplaintDetails>();
		try {
			ComplaintDetails req = objectMapper.readValue(complaintJson, ComplaintDetails.class);
			ComplaintDetails res = complaintService.create(req);

			result.setCode("0000");
			result.setMessage("Complaint created successfully");
			return result;
		} catch (IllegalArgumentException e) {
			result.setCode("9999");
			result.setMessage(e.getMessage());
			return result;
		} catch (Exception e) {
			// log.error("Error creating complaint", e);
			result.setCode("9999");
			result.setMessage("Failed to create complaint ," + e.getMessage());
			return result;
		}
	}

	// ── UPDATE ────────────────────────────────────────────────────────────

	@PostMapping(value = "/UpdateComplaint", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public Result<ComplaintDetails> update(@RequestPart("complaint") String complaintJson) {
		Result<ComplaintDetails> result = new Result<ComplaintDetails>();
		try {
			ComplaintDetails req = objectMapper.readValue(complaintJson, ComplaintDetails.class);
			if (req.getId() == null) {
				result.setCode("9999");
				result.setMessage("Complaint ID is required for update");
				return result;
			}
			ComplaintDetails res = complaintService.update(req.getId(), req);
			result.setCode("0000");
			result.setMessage("Complaint updated successfully");
			// result.setData(res);
			return result;
		} catch (IllegalArgumentException e) {
			result.setCode("9999");
			result.setMessage(e.getMessage());
			return result;
		} catch (java.util.NoSuchElementException e) {
			result.setCode("9999");
			result.setMessage(e.getMessage());
			return result;
		} catch (Exception e) {
			// log.error("Error updating complaint", e);
			result.setCode("9999");
			result.setMessage("Failed to update complaint");
			return result;
		}
	}

	@PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public Result<ComplaintDetails> createComplaint(@RequestPart("complaint") String complaintJson) {
		Result<ComplaintDetails> result = new Result<ComplaintDetails>();
		try {
			ComplaintDetails req = objectMapper.readValue(complaintJson, ComplaintDetails.class);
			ComplaintDetails res = complaintService.createComplaint(req);

			result.setCode("0000");
			result.setMessage("Complaint created successfully");
			result.setData(res);
			return result;
		} catch (IllegalArgumentException e) {
			e.getStackTrace();
			result.setCode("9999");
			result.setMessage(e.getMessage());
			return result;
		} catch (Exception e) {
			// log.error("Error creating complaint", e);
			e.getStackTrace();
			result.setCode("9999");
			result.setMessage("Failed to create complaint ," + e.getMessage());
			return result;
		}
	}

	// ── UPDATE ────────────────────────────────────────────────────────────

	@PostMapping(value = "/update", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public Result<ComplaintDetails> updateComplaint(@RequestPart("complaint") String complaintJson) {
		Result<ComplaintDetails> result = new Result<ComplaintDetails>();
		try {
			ComplaintDetails req = objectMapper.readValue(complaintJson, ComplaintDetails.class);
			if (req.getId() == null) {
				result.setCode("9999");
				result.setMessage("Complaint ID is required for update");
				return result;
			}
			ComplaintDetails res = complaintService.updateComplaint(req.getId(), req);
			result.setCode("0000");
			result.setMessage("Complaint updated successfully");
			// result.setData(res);
			return result;
		} catch (IllegalArgumentException e) {
			result.setCode("9999");
			result.setMessage(e.getMessage());
			return result;
		} catch (java.util.NoSuchElementException e) {
			result.setCode("9999");
			result.setMessage(e.getMessage());
			return result;
		} catch (Exception e) {
			// log.error("Error updating complaint", e);
			result.setCode("9999");
			result.setMessage("Failed to update complaint");
			return result;
		}
	}
	// ── GET BY ID ─────────────────────────────────────────────────────────

	@GetMapping("/{id}")
	public Result<ComplaintDetails> getById(@PathVariable Long id) {
		Result<ComplaintDetails> result = new Result<ComplaintDetails>();
		try {
			result.setCode("0000");
			result.setMessage("Complaint updated successfully");
			result.setData(complaintService.findById(id));
			return result;
		} catch (java.util.NoSuchElementException e) {
			result.setCode("404");
			result.setMessage(e.getMessage());
			return result;
		}
	}

	// ── PAGINATED LIST ────────────────────────────────────────────────────

	@PostMapping("/page")
	public Page<ComplaintDetails> getPage(@RequestBody PageRequestData req) {
		return complaintService.getPage(req);
	}

	// ── COUNT (KPI) ───────────────────────────────────────────────────────

	@GetMapping("/count")
	public ResponseEntity<ComplaintCountDto> getCount() {
		return ResponseEntity.ok(complaintService.getCount());
	}

	// ── RETURN ────────────────────────────────────────────────────────────

	@PostMapping("/{id}/return")
	public Result<ComplaintDetails> markAsReturned(@PathVariable Long id) {
		Result<ComplaintDetails> result = new Result<ComplaintDetails>();
		try {
			complaintService.markAsReturned(id);
			result.setCode("0000");
			result.setMessage("Complaint marked as returned");
			return result;
		} catch (java.util.NoSuchElementException e) {
			result.setCode("404");
			result.setMessage(e.getMessage());
			return result;
		} catch (Exception e) {
			result.setCode("9999");
			result.setMessage(e.getMessage());
			return result;
		}
	}

	// ── DELETE ────────────────────────────────────────────────────────────

	@DeleteMapping("/{id}")
	public Result<ComplaintDetails> delete(@PathVariable Long id) {
		Result<ComplaintDetails> result = new Result<ComplaintDetails>();
		try {
			complaintService.delete(id);
			result.setCode("0000");
			result.setMessage("Complaint deleted");
			return result;
		} catch (java.util.NoSuchElementException e) {
			result.setCode("404");
			result.setMessage(e.getMessage());
			return result;
		} catch (Exception e) {
			// log.error("Error deleting complaint id={}", id, e);
			result.setCode("9999");
			result.setMessage(e.getMessage());
			return result;
		}
	}

	// ── ATTACHMENT: UPLOAD ────────────────────────────────────────────────

	@PostMapping(value = "/UploadComplaintAttachment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public Result<ComplaintDetails> uploadAttachment(@RequestParam("complaintId") Long complaintId,
			@RequestParam("file") MultipartFile file) {
		Result<ComplaintDetails> result = new Result<ComplaintDetails>();
		try {
			ComplaintDetails dto = complaintService.uploadAttachment(complaintId, file);
			result.setCode("0000");
			result.setMessage("Attachment uploaded");
			result.setData(dto);
			return result;
		} catch (java.util.NoSuchElementException e) {
			result.setCode("404");
			result.setMessage(e.getMessage());
			return result;
		} catch (Exception e) {
			// log.error("Error uploading attachment for complaint={}", complaintId, e);
			result.setCode("9999");
			result.setMessage("Upload failed");
			return result;
		}
	}

	// ── ATTACHMENT: DELETE ────────────────────────────────────────────────

	@DeleteMapping("/complaint-attachment/{id}")
	public Result<ComplaintDetails> deleteAttachment(@PathVariable Long id) {
		Result<ComplaintDetails> result = new Result<ComplaintDetails>();
		try {
			complaintService.deleteAttachment(id);
			result.setCode("0000");
			result.setMessage("Attachment deleted");
			return result;
		} catch (java.util.NoSuchElementException e) {
			result.setCode("404");
			result.setMessage(e.getMessage());
			return result;
		}
	}

	// ── ATTACHMENT: LIST ──────────────────────────────────────────────────

	@GetMapping("/complaint-attachments/{complaintId}")
	public List<ComplaintAttachment> getAttachments(@PathVariable Long complaintId) {
		return complaintService.getAttachments(complaintId);
	}

	@GetMapping("/complaint-number")
	public String getComplaintNumber() {
		return complaintService.getComplaintNumber();
	}
	
	@GetMapping("/products/{docNum}")
	public List<ProductMaster> getDocNumProducts(@PathVariable Integer docNum ) {
		return complaintService.getDocNumProducts(docNum);
	}
	
	// ── Export ALL (with optional filters) ───────────────────────────────────
    /**
     * GET /api/complaint/export
     *
     * Query params (all optional):
     *   search    — free-text against complaintNo / customerName / code
     *   status    — OPEN | IN_PROGRESS | RESOLVED | CLOSED | REJECTED
     *   startDate — yyyy-MM-dd
     *   endDate   — yyyy-MM-dd
     *
     * Returns an .xlsx file — one summary sheet + one sheet per complaint.
     */
    @PostMapping("/export")
    public void exportAll(
            HttpServletResponse response,@RequestBody PageRequestData p
    ) throws IOException {
        exportService.exportToExcel(response, p.getSearch(), p.getStatus(), p.getStartDate(), p.getEndDate(),p.getCustomerId());
    }
 
    // ── Export SINGLE complaint ───────────────────────────────────────────────
    /**
     * GET /api/complaint/export/{complaintNo}
     *
     * Downloads an Excel for a single complaint identified by its complaintNo
     * (e.g. CMP-2026-001).
     */
//    @GetMapping("/export/{complaintNo}")
//    public void exportSingle(
//            HttpServletResponse response,
//            @PathVariable String complaintNo
//    ) throws IOException {
// 
//        ComplaintDetails c = complaintRepo
//                .findByComplaintNoForExport(complaintNo)
//                .orElse(null);
// 
//        if (c == null) {
//            response.sendError(404, "Complaint not found: " + complaintNo);
//            return;
//        }
// 
//        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
//        response.setHeader("Content-Disposition",
//                "attachment; filename=\"" + complaintNo + ".xlsx\"");
// 
//        // Reuse the same export service but with a single-item list
//        exportService.exportSingleToExcel(response, c);
//    }
    
    @GetMapping("/delivery/{customerCode}")
	public Result<List<DeliveryDto>> getCustomerDeliveryList(@PathVariable String customerCode) {
		return complaintService.getCustomerDeliveryList(customerCode);
	}
    @GetMapping("/delivery/item/{docEntry}")
	public Result<List<CustomerDeliveryItem>> getCustomerDeliveryItemList(@PathVariable Integer docEntry) {
		return complaintService.getCustomerDeliveryItemList(docEntry);
	}
    
    @GetMapping("/complaints/customers")
 	public List<Customer> getCustomerList() {
 		return complaintService.getCustomerList();
 	}
}