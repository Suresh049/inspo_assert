package com.inspoworks.ats.api.quality.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.QcSetup;
import com.inspoworks.ats.api.quality.service.QcSetupService;

@RestController
@RequestMapping("/rest/api/v1/qc-setup")
@CrossOrigin("*")
public class QcSetupController {

    private final QcSetupService service;

    public QcSetupController(QcSetupService service) {
        this.service = service;
    }

    @PostMapping
    public Result<QcSetup> create(@RequestBody QcSetup qcSetup) {
        return service.save(qcSetup);
    }

    @GetMapping
    public ResponseEntity<List<QcSetup>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<QcSetup> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @PutMapping
    public Result<QcSetup> update(
            @RequestBody QcSetup qcSetup) {

        return service.update(qcSetup);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
        
    }
}
