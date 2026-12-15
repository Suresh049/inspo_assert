//package com.inspoworks.ats.api.quality.service;
//
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Optional;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import com.inspoworks.ats.api.quality.QcGatePass;
//import com.inspoworks.ats.api.quality.QcGatePassReading;
//import com.inspoworks.ats.api.quality.repository.QcGatePassRepository;
//
//@Service
//public class QcGatePassService {
//
//	@Autowired
//    private  QcGatePassRepository qcGatePassRepository;
//
//  
//
//    public List<QcGatePass> getAll() {
//        return qcGatePassRepository.findAll();
//    }
//
//    public Optional<QcGatePass> getById(Long id) {
//        return qcGatePassRepository.findById(id);
//    }
//
//    public QcGatePass create(QcGatePass qcGatePass) {
//
//        if (qcGatePass.getGatePassNo() == null || qcGatePass.getGatePassNo().isBlank()) {
//            qcGatePass.setGatePassNo(generateGatePassNo());
//        }
//
//        if (qcGatePass.getPostingDate() == null) {
//            qcGatePass.setPostingDate(LocalDate.now());
//        }
//
//        if (qcGatePass.getReadings() != null) {
//
//            int lineNo = 1;
//
//            for (QcGatePassReading reading : qcGatePass.getReadings()) {
//
//              //  reading.setQcGatePass(qcGatePass);
//
//                if (reading.getLineNo() == null) {
//                    reading.setLineNo(lineNo++);
//                }
//            }
//        }
//
//        deriveOverallVerdict(qcGatePass);
//
//        return qcGatePassRepository.save(qcGatePass);
//    }
//
//    public QcGatePass update(Long id, QcGatePass request) {
//
//        QcGatePass existing = qcGatePassRepository.findById(id)
//                .orElseThrow(() -> new RuntimeException("QC Gate Pass not found with id: " + id));
//
//        existing.setPostingDate(request.getPostingDate());
//        existing.setDocumentDate(request.getDocumentDate());
//        existing.setDocType(request.getDocType());
//        existing.setProdOrder(request.getProdOrder());
//        existing.setItemCode(request.getItemCode());
//        existing.setBatchSerial(request.getBatchSerial());
//        existing.setInspectorId(request.getInspectorId());
//        existing.setStatus(request.getStatus());
//        existing.setVendorCode(request.getVendorCode());
//        existing.setRemarks(request.getRemarks());
//
//        existing.getReadings().clear();
//
//        if (request.getReadings() != null) {
//
//            for (QcGatePassReading reading : request.getReadings()) {
//
//               // reading.setQcGatePass(existing);
//
//                existing.getReadings().add(reading);
//            }
//        }
//
//        deriveOverallVerdict(existing);
//
//        return qcGatePassRepository.save(existing);
//    }
//
//    public void delete(Long id) {
//        qcGatePassRepository.deleteById(id);
//    }
//
//    private void deriveOverallVerdict(QcGatePass qcGatePass) {
//
//        boolean failed = false;
//
//        if (qcGatePass.getReadings() != null) {
//
//            for (QcGatePassReading reading : qcGatePass.getReadings()) {
//
//                if ("FAIL".equalsIgnoreCase(reading.getVerdict())) {
//                    failed = true;
//                    break;
//                }
//            }
//        }
//
//        qcGatePass.setVerdict(failed ? "REJECTED" : "ACCEPTED");
//    }
//
//    private String generateGatePassNo() {
//
//        long count = qcGatePassRepository.count() + 1;
//
//        return String.format("QCGP-%06d", count);
//    }
//}
