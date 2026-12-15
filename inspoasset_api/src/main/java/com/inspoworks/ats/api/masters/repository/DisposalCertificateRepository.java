package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.DisposalCertificate;

@Repository
public interface DisposalCertificateRepository extends BaseRepository<DisposalCertificate, String> {

	List<DisposalCertificate> findByDisposalId(String disposalId);

	List<DisposalCertificate> findByDisposalIdAndStatus(String disposalId, String status);

	List<DisposalCertificate> findByCertificateNumber(String certificateNumber);

	List<DisposalCertificate> findByOrderByIssuedDateDesc();

}
