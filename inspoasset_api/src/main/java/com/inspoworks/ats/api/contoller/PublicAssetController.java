package com.inspoworks.ats.api.contoller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.amazonaws.services.s3.model.S3Object;
import com.inspoworks.ats.api.base.controller.BaseRestController;
import com.inspoworks.ats.api.service.FileStorageService;

@RestController
public class PublicAssetController implements BaseRestController {

	@Autowired
	private FileStorageService fileStorageService;

	@GetMapping("/public/asset")
	public ResponseEntity<Resource> getPublicAsset(@RequestParam("key") String key, HttpServletRequest request) {
		String cleanedKey = sanitizeKey(key);
		if (cleanedKey == null) {
			return ResponseEntity.badRequest().build();
		}

		S3Object s3Object = fileStorageService.loadS3ObjectByKey(cleanedKey);
		if (s3Object == null) {
			return ResponseEntity.notFound().build();
		}

		String contentType = s3Object.getObjectMetadata() != null ? s3Object.getObjectMetadata().getContentType() : null;
		if (contentType == null || contentType.trim().isEmpty()) {
			contentType = request.getServletContext().getMimeType(cleanedKey);
		}
		if (contentType == null || contentType.trim().isEmpty()) {
			contentType = "application/octet-stream";
		}

		Resource resource = new InputStreamResource(s3Object.getObjectContent());
		String fileName = cleanedKey.contains("/") ? cleanedKey.substring(cleanedKey.lastIndexOf('/') + 1) : cleanedKey;

		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(contentType))
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\"")
				.body(resource);
	}

	private String sanitizeKey(String key) {
		if (key == null) {
			return null;
		}
		String cleaned = key.trim();
		while (cleaned.startsWith("/")) {
			cleaned = cleaned.substring(1);
		}
		if (cleaned.isEmpty() || cleaned.contains("..")) {
			return null;
		}
		return cleaned;
	}
}
