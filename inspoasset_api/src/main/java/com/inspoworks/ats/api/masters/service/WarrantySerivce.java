package com.inspoworks.ats.api.masters.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.repository.NotificationRepository;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.service.ExpiryNotificationService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.DurationUtil;
import com.inspoworks.ats.api.masters.model.Warranty;
import com.inspoworks.ats.api.masters.model.WarrantyDocument;
import com.inspoworks.ats.api.masters.repository.WarrantyRepository;
import com.inspoworks.ats.api.masters.repository.WarrantyDocumentRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.model.File;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.repository.FileRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.service.FileStorageService;

@Component
public class WarrantySerivce implements BaseService<Warranty, String> {

	private Logger logger = LogManager.getLogger(WarrantySerivce.class);

	@Autowired
	private WarrantyRepository warrantyRepository;

	@Autowired
	private WarrantyDocumentRepository warrantyDocumentRepository;

	@Autowired
	private UserRepository repository;

	@Autowired
	private AssetRepository assetRepository;

	@Autowired
	private FileStorageService fileStorageService;

	@Autowired
	private FileRepository fileRepository;

	@Autowired
	private NotificationRepository notificationRepository;
	@Autowired
	private ExpiryNotificationService expiryNotificationService;

	private static final List<String> ALLOWED_TYPES = List.of(
		"application/pdf", "image/jpeg", "image/png",
		"application/msword",
		"application/vnd.openxmlformats-officedocument.wordprocessingml.document","audio/mpeg", "audio/mp4", "audio/mp3","audio/wav", "audio/x-wav", "audio/ogg",
        "video/mp4", "video/mpeg", "video/quicktime", "video/x-msvideo", "video/webm", "video/x-matroska"
	);

	@Override
	public List<Warranty> findAll() {
		try {
			List<Warranty> warranties = warrantyRepository.findAll();
			for (Warranty w : warranties) {
				enrich(w);
			}
			return warranties;
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Warranty findById(String id) {
		try {
			Optional<Warranty> warranty = warrantyRepository.findById(id);
			if (warranty.isPresent()) {
				enrich(warranty.get());
				return warranty.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<Warranty> create(Warranty t) {
		return create(t, null);
	}


	@Transactional
public Result<Warranty> create(Warranty t, MultipartFile[] files) {
    Result<Warranty> result = new Result<>();
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user == null) {
            result.setCode("1111");
            result.setMessage("User not found");
            return result;
        }

        if (t.getWarrantyName() == null || t.getWarrantyName().isBlank()) {
            result.setCode("1111");
            result.setMessage("Warranty name is required");
            return result;
        }
        if (t.getExpiryDate() == null) {
            result.setCode("1111");
            result.setMessage("Expiry date is required");
            return result;
        }

        Asset asset = assetRepository.findById(t.getAssetId()).orElse(null);
        if (asset == null) {
            result.setCode("1111");
            result.setMessage("Asset not found: " + t.getAssetId());
            return result;
        }
        if (asset.getPurchasedOn() == null) {
            result.setCode("1111");
            result.setMessage("Asset has no purchase date set — cannot calculate warranty duration");
            return result;
        }

        int months = DurationUtil.calculateMonths(asset.getPurchasedOn(), t.getExpiryDate());
        t.setDurationMonths(months);

        // t.setWarrantyId(CommonUtil.getID("WAR", warrantyRepository.count()));
		t.setWarrantyId(generateNextWarrantyId());
        CommonUtil.setCreatedOn(t);
        warrantyRepository.save(t);

        if (files != null && files.length > 0) {
            attachFiles(t.getWarrantyId(), files);
        }
        expiryNotificationService.checkAndNotifyOnWarrantyCreate(t.getWarrantyId());
        enrich(t);

        result.setCode("0000");
        result.setMessage(StringIteration.SUCCESSFULLYCREATED);
        result.setData(t);

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage("Error while creating warranty: " + e.getMessage());
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}

private String generateNextWarrantyId() {
    Optional<String> maxId = warrantyRepository.findMaxWarrantyId();
    int nextNum = 1;
    if (maxId.isPresent()) {
        String numericPart = maxId.get().replaceAll("[^0-9]", ""); // "WAR007" -> "007"
        nextNum = Integer.parseInt(numericPart) + 1;
    }
    return "WAR" + String.format("%03d", nextNum); // WAR008, WAR009, ...
}
	@Override
	public Result<Warranty> update(Warranty t) {
		return update(t, null);
	}

	@Transactional
	public Result<Warranty> update(Warranty t, MultipartFile[] newFiles) {
		Result<Warranty> result = new Result<>();
		try {
			Optional<Warranty> existingOpt = warrantyRepository.findById(t.getWarrantyId());
			if (existingOpt.isEmpty()) {
				result.setCode("1111");
				result.setMessage(StringIteration.NOTFOUND);
				return result;
			}

			Warranty existing = existingOpt.get();

			Asset asset = assetRepository.findById(existing.getAssetId()).orElse(null);
			if (asset == null || asset.getPurchasedOn() == null) {
				result.setCode("1111");
				result.setMessage("Cannot recalculate duration — asset or purchase date missing");
				return result;
			}
			if (t.getExpiryDate() != null && !t.getExpiryDate().equals(existing.getExpiryDate())) {
						existing.setExpiryNotified(false);
			}
			existing.setWarrantyName(t.getWarrantyName());
			existing.setWarrantyNumber(t.getWarrantyNumber());
			existing.setExpiryDate(t.getExpiryDate());
			existing.setNotes(t.getNotes());
			existing.setDurationMonths(DurationUtil.calculateMonths(asset.getPurchasedOn(), t.getExpiryDate()));
            existing.setRenewalReminderDays(t.getRenewalReminderDays());
			CommonUtil.setModifiedOn(existing);

			
			warrantyRepository.save(existing);
            expiryNotificationService.checkAndNotifyOnWarrantyCreate(t.getWarrantyId());   
			if (newFiles != null && newFiles.length > 0) {
				attachFiles(existing.getWarrantyId(), newFiles);
			}

			enrich(existing);

			result.setCode("0000");
			result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
			result.setData(existing);

		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error while updating warranty: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	@Transactional
	public Result<Warranty> delete(String id) {
		Result<Warranty> result = new Result<>();
		try {
			Optional<Warranty> warranty = warrantyRepository.findById(id);
			if (warranty.isPresent()) {

				
				List<WarrantyDocument> docs = warrantyDocumentRepository.findByWarrantyId(id);
				for (WarrantyDocument doc : docs) {
					fileRepository.findById(doc.getFileId()).ifPresent(file -> {
						try {
							Files.deleteIfExists(Paths.get(file.getPath()));
						} catch (IOException ignored) {}
						fileRepository.delete(file);
					});
				}
				warrantyDocumentRepository.deleteAll(docs);
                notificationRepository.deleteByWarrantyId(id);

				warrantyRepository.delete(warranty.get());
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYDELETED);
			} else {
				result.setCode("1111");
				result.setMessage(StringIteration.NOTFOUND);
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error while deleting warranty: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}


	@Transactional
public Result<String> deleteDocument(String fileId) {
    Result<String> result = new Result<>();
    try {
        WarrantyDocument doc = warrantyDocumentRepository.findByFileId(fileId);
        if (doc == null) {
            result.setCode("1111");
            result.setMessage("Document mapping not found for fileId: " + fileId);
            return result;
        }

        warrantyDocumentRepository.delete(doc);

        fileRepository.findById(fileId).ifPresent(file -> {
            try {
                Files.deleteIfExists(Paths.get(file.getPath()));
            } catch (IOException ignored) {}
            fileRepository.delete(file);
        });

        result.setCode("0000");
        result.setMessage("Document deleted successfully");
        result.setData(fileId);

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage("Error while deleting document: " + e.getMessage());
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}
	
	public Result<List<Warranty>> getWarrantiesByAsset(String assetId) {
		Result<List<Warranty>> result = new Result<>();
		try {
			List<Warranty> warranties = warrantyRepository.findByAssetId(assetId);
			for (Warranty w : warranties) {
				enrich(w);
			}
			result.setCode("0000");
			result.setMessage("Success");
			result.setData(warranties);
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error while fetching warranties: " + e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	

	private void enrich(Warranty w) {
		w.setDurationDisplay(DurationUtil.formatDuration(
				w.getDurationMonths() != null ? w.getDurationMonths() : 0));
		w.setStatus(computeStatus(w.getExpiryDate()));
		w.setAttachments(warrantyDocumentRepository.findByWarrantyId(w.getWarrantyId()));
	}

	private String computeStatus(LocalDateTime expiryDate) {
		if (expiryDate != null && expiryDate.isAfter(LocalDateTime.now())) {
			return "ACTIVE";
		}
		return "EXPIRED";
	}

	private void attachFiles(String warrantyId, MultipartFile[] files) throws Exception {
		for (MultipartFile f : files) {
			if (!ALLOWED_TYPES.contains(f.getContentType())) {
				throw new IllegalArgumentException("Unsupported file type: " + f.getContentType());
			}
		}

		Result<List<File>> storageResult = fileStorageService.multiStoreFileLocally(files);
		if (!"0000".equals(storageResult.getCode()) || storageResult.getData() == null) {
			throw new RuntimeException(storageResult.getMessage());
		}

		for (File file : storageResult.getData()) {
			WarrantyDocument doc = new WarrantyDocument();
			doc.setDocId(UUID.randomUUID().toString());
			doc.setWarrantyId(warrantyId);
			doc.setFileId(file.getFileId());
			doc.setFileName(file.getFileName());
			doc.setFileType(file.getFileType());
			doc.setFileUrl(file.getUrl());
			doc.setFilePath(file.getPath());
			doc.setFileSize(file.getSize());
			doc.setUploadedDate(new Date());
			warrantyDocumentRepository.save(doc);
		}
	}
}