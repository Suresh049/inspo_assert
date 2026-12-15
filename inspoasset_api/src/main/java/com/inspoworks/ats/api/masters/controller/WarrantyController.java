package com.inspoworks.ats.api.masters.controller;

import java.util.List;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.Warranty;
import com.inspoworks.ats.api.masters.service.WarrantySerivce;

@RestController
public class WarrantyController implements BaseCrudController<Warranty, String> {

	@Autowired
	private WarrantySerivce serivce;

	@GetMapping("/warranties")
	@Override
	public Iterable<Warranty> findAll() {
		return serivce.findAll();
	}

	@GetMapping("/warranty/{id}")
	@Override
	public Warranty findById(@PathVariable String id) {
		return serivce.findById(id);
	}

	
	@PostMapping("warranty")
	@Override
	public Result<Warranty> create(@RequestBody Warranty t) {
		return serivce.create(t, null);
	}


	@PostMapping(value = "/warranty/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public Result<Warranty> createWithAttachments(
        @RequestParam("warrantyName") String warrantyName,
        @RequestParam(value = "warrantyNumber", required = false) String warrantyNumber,
        @RequestParam("expiryDate") 
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime expiryDate,
        @RequestParam("assetId") String assetId,
        @RequestParam(value = "notes", required = false) String notes,
        @RequestParam(value = "renewalReminderDays", required = false) Integer renewalReminderDays,
		@RequestParam(value = "file", required = false) MultipartFile[] files) {

    Warranty t = new Warranty();
    t.setWarrantyName(warrantyName);
    t.setWarrantyNumber(warrantyNumber);
    t.setExpiryDate(expiryDate);
    t.setAssetId(assetId);
    t.setNotes(notes);
    t.setRenewalReminderDays(renewalReminderDays);
    return serivce.create(t, files);
}
	@PutMapping("/warranty")
	@Override
	public Result<Warranty> update(@RequestBody Warranty t) {
		return serivce.update(t, null);
	}

	
	@PutMapping(value = "/warranty/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public Result<Warranty> updateWithAttachments(
			@RequestPart("warranty") Warranty t,
			@RequestPart(value = "file", required = false) MultipartFile[] files) {
		return serivce.update(t, files);
	}

	@DeleteMapping("/warranty/{id}")
	@Override
	public Result<Warranty> delete(@PathVariable String id) {
		return serivce.delete(id);
	}
	@DeleteMapping("/warranty/document/{fileId}")
	public Result<String> deleteWarrantyDocument(@PathVariable String fileId) {
		return serivce.deleteDocument(fileId);
	}
	@GetMapping("/warranty/asset/{assetId}")
	public Result<List<Warranty>> getWarrantiesByAsset(@PathVariable String assetId) {
		return serivce.getWarrantiesByAsset(assetId);
	}
}