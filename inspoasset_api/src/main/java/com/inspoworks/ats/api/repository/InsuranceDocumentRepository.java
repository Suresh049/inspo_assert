package com.inspoworks.ats.api.repository;


import java.util.List;
import org.springframework.stereotype.Repository;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.model.InsuranceDocument;

@Repository
public interface InsuranceDocumentRepository extends BaseRepository<InsuranceDocument, String> {

    List<InsuranceDocument> findByInsuranceId(String insuranceId);

    InsuranceDocument findByFileId(String fileId);
}
