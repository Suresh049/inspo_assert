package com.inspoworks.ats.api.masters.repository;


import com.inspoworks.ats.api.masters.model.CaseDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CaseDocumentRepository extends JpaRepository<CaseDocument, String> {
    List<CaseDocument> findByCaseId(String caseId);
    CaseDocument findByFileId(String fileId);
}
