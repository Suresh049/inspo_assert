package com.inspoworks.ats.api.masters.controller;



import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.ContractDocument;
import com.inspoworks.ats.api.masters.service.ContractDocumentService;

@RestController
@RequestMapping("/rest/api/v1")
public class ContractDocumentController {

    @Autowired
    private ContractDocumentService contractDocumentService;

    @PostMapping("/contractDocuments/upload/{contractId}")
    public Result<List<ContractDocument>> uploadDocuments(
            @PathVariable String contractId,
            @RequestParam("file") MultipartFile[] files,
            @RequestParam(value = "description", required = false) String[] descriptions) {
        return contractDocumentService.uploadDocumentsForContract(contractId, files, descriptions);
    }

    @GetMapping("/contractDocuments/{contractId}")
    public Result<List<ContractDocument>> getDocuments(@PathVariable String contractId) {
        return contractDocumentService.getDocumentsByContract(contractId);
    }

    @DeleteMapping("/contractDocuments/{fileId}")
    public Result<String> deleteDocument(@PathVariable String fileId) {
        return contractDocumentService.deleteContractDocument(fileId);
    }
}
