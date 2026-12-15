package com.inspoworks.ats.api.service;


import java.util.List;
import java.util.Date;
import java.util.UUID;
import java.util.ArrayList;
import java.io.IOException;
import java.nio.file.Files;

import java.nio.file.Paths;
import com.inspoworks.ats.api.model.File;
import com.inspoworks.ats.api.model.FileResponse;
import com.inspoworks.ats.api.service.FileStorageService;
import com.inspoworks.ats.api.repository.FileRepository;
import com.inspoworks.ats.api.repository.InsuranceDocumentRepository;
import com.inspoworks.ats.api.base.model.Result;
import org.springframework.web.multipart.MultipartFile;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.masters.repository.InsuranceRepository;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;


import com.inspoworks.ats.api.model.InsuranceDocument;

@Service
public class InsuranceDocumentService {

    @Autowired
	private InsuranceRepository insuranceRepository;

     @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private FileRepository fileRepository;

     @Autowired
    private InsuranceDocumentRepository insuranceDocumentRepository;

   
 private static final List<String> ALLOWED_TYPES = List.of(
        "application/pdf",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "image/png", "image/jpeg", "audio/mpeg", "audio/mp4","audio/mp3","audio/wav", "audio/x-wav", "audio/ogg",
        "video/mp4", "video/mpeg", "video/quicktime", "video/x-msvideo", "video/webm", "video/x-matroska"

    );
    @Transactional
public Result<List<InsuranceDocument>> uploadDocumentsForInsurance(
        String insuranceId, MultipartFile[] files, String[] descriptions) {

    Result<List<InsuranceDocument>> result = new Result<>();
    try {
        if (files == null || files.length == 0) {
            result.setCode("1111");
            result.setMessage("No files provided");
            return result;
        }

        if (!insuranceRepository.existsById(insuranceId)) {
            result.setCode("1111");
            result.setMessage("Insurance not found: " + insuranceId);
            return result;
        }

        for (MultipartFile f : files) {
            if (!ALLOWED_TYPES.contains(f.getContentType())) {
                result.setCode("1111");
                result.setMessage("Unsupported file type: " + f.getContentType()
                        + " (" + f.getOriginalFilename() + ")");
                return result;
            }
        }

        Result<List<File>> storageResult = fileStorageService.multiStoreFileLocally(files);

        if (!"0000".equals(storageResult.getCode()) || storageResult.getData() == null) {
            result.setCode(storageResult.getCode());
            result.setMessage(storageResult.getMessage());
            return result;
        }

        List<File> storedFiles = storageResult.getData();
        List<InsuranceDocument> savedDocs = new ArrayList<>();
        List<String> failures = new ArrayList<>();

        for (int i = 0; i < storedFiles.size(); i++) {
            File file = storedFiles.get(i);
            try {
                String desc = (descriptions != null && i < descriptions.length)
                        ? descriptions[i]
                        : null;

                InsuranceDocument doc = new InsuranceDocument();
                doc.setDocId(UUID.randomUUID().toString());
                doc.setInsuranceId(insuranceId);
                doc.setFileId(file.getFileId());
                doc.setFileName(file.getFileName());
                doc.setFileType(file.getFileType());
                doc.setFileUrl(file.getUrl());
                doc.setFilePath(file.getPath());
                doc.setFileSize(file.getSize());
                doc.setUploadedDate(new Date());
                doc.setDescription(desc);

                insuranceDocumentRepository.save(doc);
                savedDocs.add(doc);
            } catch (Exception ex) {
                failures.add(file.getFileName() + ": " + ex.getMessage());
            }
        }

        if (savedDocs.isEmpty()) {
            result.setCode("1111");
            result.setMessage("All document mappings failed: " + String.join("; ", failures));
            return result;
        }

        result.setCode(failures.isEmpty() ? "0000" : "0001");
        result.setMessage(failures.isEmpty()
                ? "Documents uploaded and mapped successfully"
                : "Uploaded with partial failures: " + String.join("; ", failures));
        result.setData(savedDocs);

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage("Error while uploading insurance documents: " + e.getMessage());
    }
    return result;
}

public Result<List<InsuranceDocument>> getDocumentsByInsurance(String insuranceId) {
    Result<List<InsuranceDocument>> result = new Result<>();
    result.setCode("0000");
    result.setMessage("Success");
    result.setData(insuranceDocumentRepository.findByInsuranceId(insuranceId));
    return result;
}

@Transactional
public Result<String> deleteInsuranceDocument(String fileId) {
    Result<String> result = new Result<>();
    try {
        InsuranceDocument doc = insuranceDocumentRepository.findByFileId(fileId);
        if (doc == null) {
            result.setCode("1111");
            result.setMessage("Document mapping not found for fileId: " + fileId);
            return result;
        }

        insuranceDocumentRepository.delete(doc);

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
    }
    return result;
}

}
