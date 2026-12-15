package com.inspoworks.ats.api.repository;
import  com.inspoworks.ats.api.model.AssetDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;


public interface AssetDocumentRepository extends JpaRepository<AssetDocument, String> {
    List<AssetDocument> findByAssetId(String assetId);
    AssetDocument findByFileId(String fileId);
}