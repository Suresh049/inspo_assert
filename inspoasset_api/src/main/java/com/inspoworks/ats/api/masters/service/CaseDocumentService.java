package com.inspoworks.ats.api.masters.service;



import java.util.List;
import java.util.Date;
import java.util.UUID;
import java.util.ArrayList;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import com.inspoworks.ats.api.model.File;
import com.inspoworks.ats.api.repository.FileRepository;
import com.inspoworks.ats.api.masters.repository.CaseRepository;
import com.inspoworks.ats.api.masters.model.CaseDocument;
import com.inspoworks.ats.api.base.model.Result;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import com.inspoworks.ats.api.masters.repository.CaseDocumentRepository;
import com.inspoworks.ats.api.service.FileStorageService;

@Service
public class CaseDocumentService {

    @Autowired
    private CaseDocumentRepository caseDocumentRepository;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private FileRepository fileRepository;

    @Autowired
    private CaseRepository caseRepository;

    private static final List<String> ALLOWED_TYPES = List.of(
        "application/pdf",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "image/png", "image/jpeg", "audio/mpeg", "audio/mp4", "audio/mp3", "audio/wav", "audio/x-wav", "audio/ogg",
        "video/mp4", "video/mpeg", "video/quicktime", "video/x-msvideo", "video/webm", "video/x-matroska"
    );

    @Transactional
    public Result<List<CaseDocument>> uploadDocumentsForCase(
            String caseId, MultipartFile[] files, String[] descriptions) {

        Result<List<CaseDocument>> result = new Result<>();
        try {
            if (files == null || files.length == 0) {
                result.setCode("1111");
                result.setMessage("No files provided");
                return result;
            }

            if (!caseRepository.existsById(caseId)) {
                result.setCode("1111");
                result.setMessage("Case not found: " + caseId);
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
            List<CaseDocument> savedDocs = new ArrayList<>();
            List<String> failures = new ArrayList<>();

            for (int i = 0; i < storedFiles.size(); i++) {
                File file = storedFiles.get(i);
                try {
                    String desc = (descriptions != null && i < descriptions.length)
                            ? descriptions[i]
                            : null;

                    CaseDocument doc = new CaseDocument();
                    doc.setDocId(UUID.randomUUID().toString());
                    doc.setCaseId(caseId);
                    doc.setFileId(file.getFileId());
                    doc.setFileName(file.getFileName());
                    doc.setFileType(file.getFileType());
                    doc.setFileUrl(file.getUrl());
                    doc.setFilePath(file.getPath());
                    doc.setFileSize(file.getSize());
                    doc.setUploadedDate(new Date());
                    doc.setDescription(desc);

                    caseDocumentRepository.save(doc);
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
            result.setMessage("Error while uploading case documents: " + e.getMessage());
        }
        return result;
    }

    public Result<List<CaseDocument>> getDocumentsByCase(String caseId) {
        Result<List<CaseDocument>> result = new Result<>();
        result.setCode("0000");
        result.setMessage("Success");
        result.setData(caseDocumentRepository.findByCaseId(caseId));
        return result;
    }

    @Transactional
    public Result<String> deleteDocument(String fileId) {
        Result<String> result = new Result<>();
        try {
            CaseDocument doc = caseDocumentRepository.findByFileId(fileId);
            if (doc == null) {
                result.setCode("1111");
                result.setMessage("Document mapping not found for fileId: " + fileId);
                return result;
            }

            caseDocumentRepository.delete(doc);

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
