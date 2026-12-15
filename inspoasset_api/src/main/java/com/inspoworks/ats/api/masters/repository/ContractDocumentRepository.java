package com.inspoworks.ats.api.masters.repository;


import java.util.List;
import org.springframework.stereotype.Repository;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.ContractDocument;

@Repository
public interface ContractDocumentRepository extends BaseRepository<ContractDocument, String> {

    List<ContractDocument> findByContractId(String contractId);

    ContractDocument findByFileId(String fileId);
}