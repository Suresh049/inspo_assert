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
import com.inspoworks.ats.api.service.AssetDocumentService;
import com.inspoworks.ats.api.repository.FileRepository;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.model.AssetDocument;
import com.inspoworks.ats.api.base.model.Result;
import org.springframework.web.multipart.MultipartFile;



@RestController
@RequestMapping("/rest/api/v1/assetDocuments")
public class AssetDocumentController {

    @Autowired
    private AssetDocumentService assetDocumentService;

    // @PostMapping("/upload/{assetId}")
    // public Result<List<AssetDocument>> uploadDocuments(
    //         @PathVariable String assetId,
    //         @RequestParam("file") MultipartFile[] files) {
    //     return assetDocumentService.uploadDocumentsForAsset(assetId, files);
    // }
    @PostMapping("/upload/{assetId}")
    public Result<List<AssetDocument>> uploadDocuments(
            @PathVariable String assetId,
            @RequestParam("file") MultipartFile[] files,
            @RequestParam(value = "description", required = false) String[] descriptions) {
        return assetDocumentService.uploadDocumentsForAsset(assetId, files, descriptions);
    }
    @GetMapping("/{assetId}")
    public Result<List<AssetDocument>> getDocuments(@PathVariable String assetId) {
        return assetDocumentService.getDocumentsByAsset(assetId);
    }

    @DeleteMapping("/{fileId}")
    public Result<String> deleteDocument(@PathVariable String fileId) {
        return assetDocumentService.deleteDocument(fileId);
    }
}