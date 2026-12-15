package com.inspoworks.ats.api.masters.repository;

import com.inspoworks.ats.api.masters.model.WarrantyDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;


@Repository
public interface WarrantyDocumentRepository extends JpaRepository<WarrantyDocument, String> {
    List<WarrantyDocument> findByWarrantyId(String warrantyId);
    WarrantyDocument findByFileId(String fileId);
}