package com.inspoworks.ats.api.contoller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;

import com.inspoworks.ats.api.repository.FileRepository;

import com.inspoworks.ats.api.repository.InsuranceDocumentRepository;
import com.inspoworks.ats.api.base.model.Result;
import org.springframework.web.multipart.MultipartFile;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.masters.repository.InsuranceRepository;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;


import com.inspoworks.ats.api.model.InsuranceDocument;
import com.inspoworks.ats.api.service.InsuranceDocumentService;

@RestController
@RequestMapping("/rest/api/v1")
public class InsuranceDocumentController {

    @Autowired
    private InsuranceDocumentService insuranceDocumentService;

    @PostMapping("/insuranceDocuments/upload/{insuranceId}")
public Result<List<InsuranceDocument>> uploadDocuments(
        @PathVariable String insuranceId,
        @RequestParam("file") MultipartFile[] files,
        @RequestParam(value = "description", required = false) String[] descriptions) {
    return insuranceDocumentService.uploadDocumentsForInsurance(insuranceId, files, descriptions);
}

@GetMapping("/insuranceDocuments/{insuranceId}")
public Result<List<InsuranceDocument>> getDocuments(@PathVariable String insuranceId) {
    return insuranceDocumentService.getDocumentsByInsurance(insuranceId);
}

@DeleteMapping("/insuranceDocuments/{fileId}")
public Result<String> deleteDocument(@PathVariable String fileId) {
    return insuranceDocumentService.deleteInsuranceDocument(fileId);
}
}
