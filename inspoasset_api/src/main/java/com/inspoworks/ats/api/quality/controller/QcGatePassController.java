//package com.inspoworks.ats.api.quality.controller;
//
//
//import java.util.List;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.DeleteMapping;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.PathVariable;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.PutMapping;
//import org.springframework.web.bind.annotation.RequestBody;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RestController;
//
//import com.inspoworks.ats.api.quality.QcGatePass;
//import com.inspoworks.ats.api.quality.service.QcGatePassService;
//
//@RestController
//@RequestMapping("/rest/api/v1/qc-gate-pass")
//public class QcGatePassController {
//
//	@Autowired
//    private  QcGatePassService qcGatePassService;
//
//    public QcGatePassController(QcGatePassService qcGatePassService) {
//        this.qcGatePassService = qcGatePassService;
//    }
//
//    @GetMapping
//    public ResponseEntity<List<QcGatePass>> getAll() {
//        return ResponseEntity.ok(qcGatePassService.getAll());
//    }
//
//    @GetMapping("/{id}")
//    public ResponseEntity<QcGatePass> getById(@PathVariable Long id) {
//
//        return qcGatePassService.getById(id)
//                .map(ResponseEntity::ok)
//                .orElse(ResponseEntity.notFound().build());
//    }
//
//    @PostMapping
//    public ResponseEntity<QcGatePass> create(@RequestBody QcGatePass qcGatePass) {
//
//        return ResponseEntity.ok(qcGatePassService.create(qcGatePass));
//    }
//
//    @PutMapping("/{id}")
//    public ResponseEntity<QcGatePass> update(@PathVariable Long id,
//                                             @RequestBody QcGatePass qcGatePass) {
//
//        return ResponseEntity.ok(qcGatePassService.update(id, qcGatePass));
//    }
//
//    @DeleteMapping("/{id}")
//    public ResponseEntity<String> delete(@PathVariable Long id) {
//
//        qcGatePassService.delete(id);
//
//        return ResponseEntity.ok("QC Gate Pass deleted successfully");
//    }
//}
//
