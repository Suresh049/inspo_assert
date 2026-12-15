package com.inspoworks.ats.api.quality.controller;


import java.util.List;

import com.inspoworks.ats.api.quantity.model.GrAndInventoryDetailDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.almaha.GrnDocumentDto;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.InventoryTrackingDetail;
import com.inspoworks.ats.api.quality.QualityChecking;
import com.inspoworks.ats.api.quality.service.GrNumberDetailDto;
import com.inspoworks.ats.api.quality.service.QualityInspectionService;
import com.inspoworks.ats.api.quantity.model.GrnList;
import com.inspoworks.ats.api.quantity.model.QualityInspectionSummary;

@RestController
@RequestMapping("/rest/api/v1/quality-inspections")
public class QualityInspectionController {

	@Autowired
    private  QualityInspectionService qualityInspectionService;

 

    @GetMapping
    public ResponseEntity<List<QualityChecking>> getAll() {

        return ResponseEntity.ok(
                qualityInspectionService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<QualityChecking> getById(
            @PathVariable Integer id) {

        return qualityInspectionService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Result<QualityChecking> create(
            @RequestBody QualityChecking qualityInspection) {

        return qualityInspectionService.create(
                        qualityInspection);
    }


    @PutMapping("/{id}")
public Result<QualityChecking> update(
        @PathVariable Integer id,
        @RequestBody QualityChecking qualityInspection) {
    return qualityInspectionService.update(id, qualityInspection);
}
    @DeleteMapping("/{id}")
    public ResponseEntity<String> delete(
            @PathVariable Integer id) {

        qualityInspectionService.delete(id);

        return ResponseEntity.ok(
                "Quality Inspection deleted successfully");
    }
    
     
    @PostMapping("/page")
    public ResponseEntity<Page<QualityChecking>> pageData(@RequestBody PageRequestData p) {
        return ResponseEntity.ok(qualityInspectionService.pageData(p));
    }

    @GetMapping("/count")
    public QualityInspectionSummary count() {
        return qualityInspectionService.count();
    }
    
    @GetMapping("/grn-numbers/{docType}")
    public List<String> findAllGrns(@PathVariable String docType) {
        return qualityInspectionService.findAllGrns(docType);
    }
    
    @GetMapping("/doc-number")
    public String getDocNumber() {
        return qualityInspectionService.getDocNumber();
    }

    @GetMapping("/gr-numbers")
    public ResponseEntity<List<GrnList>> getAllGrNumbers() {
        return ResponseEntity.ok(qualityInspectionService.getAllGrNumbers());
    }

    @GetMapping("/production-numbers")
    public ResponseEntity<List<GrnList>> getAllProductionNumbers() {
        return ResponseEntity.ok(qualityInspectionService.getAllProductionNumbers());
    }
    public interface GrNumberProjection {
        String getGrNumber();
    }

    @GetMapping("/by-gr-number/{grNumber}")
    public Result<GrAndInventoryDetailDto> getByGrNumber(@PathVariable String grNumber) {
        return qualityInspectionService.getDetailByGrNumber(grNumber);
    }
    
    @PostMapping("/bulk/create")
    public ResponseEntity<List<GrnDocumentDto>> bulkCreate(@RequestBody List<GrnDocumentDto> t) {
        return ResponseEntity.ok(qualityInspectionService.bulkCreate(t));
    }
    
    
    @GetMapping("/tracking-details/{grNumber}")
    public ResponseEntity<List<InventoryTrackingDetail>> trackingData(@PathVariable String grNumber) {
        return ResponseEntity.ok(qualityInspectionService.trackingData(grNumber));
    }
    
    @PostMapping("/bulk/tracking-details/{id}")
    public ResponseEntity<List<InventoryTrackingDetail>> bulkCreateTrackingData(@RequestBody List<InventoryTrackingDetail> t,@PathVariable Integer id) {
        return ResponseEntity.ok(qualityInspectionService.bulkCreateTrackingData(t,id));
    }
    
    @GetMapping("/complaints/gr-numbers/{customerId}")
    public ResponseEntity<List<GrnList>> getAllComplaintsGrNumbers(@PathVariable String customerId) {
        return ResponseEntity.ok(qualityInspectionService.getAllComplaintsGrNumbers(customerId));
    }
}
