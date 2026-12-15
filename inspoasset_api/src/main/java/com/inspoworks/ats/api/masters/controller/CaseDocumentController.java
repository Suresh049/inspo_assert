package com.inspoworks.ats.api.masters.controller;



import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import com.inspoworks.ats.api.masters.service.CaseDocumentService;
import com.inspoworks.ats.api.masters.model.CaseDocument;
import com.inspoworks.ats.api.base.model.Result;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/rest/api/v1/caseDocuments")
public class CaseDocumentController {

    @Autowired
    private CaseDocumentService caseDocumentService;

    @PostMapping("/upload/{caseId}")
    public Result<List<CaseDocument>> uploadDocuments(
            @PathVariable String caseId,
            @RequestParam("file") MultipartFile[] files,
            @RequestParam(value = "description", required = false) String[] descriptions) {
        return caseDocumentService.uploadDocumentsForCase(caseId, files, descriptions);
    }

    @GetMapping("/{caseId}")
    public Result<List<CaseDocument>> getDocuments(@PathVariable String caseId) {
        return caseDocumentService.getDocumentsByCase(caseId);
    }

    @DeleteMapping("/{fileId}")
    public Result<String> deleteDocument(@PathVariable String fileId) {
        return caseDocumentService.deleteDocument(fileId);
    }
}
