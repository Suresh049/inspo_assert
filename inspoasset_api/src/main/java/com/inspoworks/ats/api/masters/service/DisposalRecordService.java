package com.inspoworks.ats.api.masters.service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.DisposalCertificate;
import com.inspoworks.ats.api.masters.model.DisposalMethod;
import com.inspoworks.ats.api.masters.model.DisposalRecord;
import com.inspoworks.ats.api.masters.repository.DisposalCertificateRepository;
import com.inspoworks.ats.api.masters.repository.DisposalMethodRepository;
import com.inspoworks.ats.api.masters.repository.DisposalRecordRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Service
public class DisposalRecordService {

	private Logger logger = LogManager.getLogger(DisposalRecordService.class);

	@Autowired
	private DisposalRecordRepository disposalRecordRepository;

	@Autowired
	private DisposalCertificateRepository certificateRepository;

	@Autowired
	private DisposalMethodRepository disposalMethodRepository;

	@Autowired
	private AssetRepository assetRepository;

	@Autowired
	private UserRepository userRepository;

	/**
	 * Create a new disposal record
	 */
	public DisposalRecord createDisposalRecord(DisposalRecord disposalRecord) {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				disposalRecord.setDisposalId(CommonUtil.getID("DIS", disposalRecordRepository.count()));
				
				if (disposalRecord.getDisposalStatus() == null || disposalRecord.getDisposalStatus().isEmpty()) {
					disposalRecord.setDisposalStatus("PENDING");
				}
				if (disposalRecord.getDisposalDate() == null) {
					disposalRecord.setDisposalDate(new Date());
				}
				
				// Calculate variance if both values are present
				if (disposalRecord.getRecoveredValue() != null && disposalRecord.getEstimatedValue() != null) {
					BigDecimal variance = disposalRecord.getRecoveredValue().subtract(disposalRecord.getEstimatedValue());
					disposalRecord.setVariance(variance);
				}
				
				CommonUtil.setCreatedOn(disposalRecord);
				return disposalRecordRepository.save(disposalRecord);
			}
		} catch (Exception e) {
			logger.error("Error creating disposal record", e);
			throw e;
		}
		return null;
	}

	/**
	 * Get all disposal records for the organization
	 */
	public List<DisposalRecord> getAllDisposalRecords() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				return disposalRecordRepository.findByOrderByDisposalDateDesc();
			}
		} catch (Exception e) {
			logger.error("Error retrieving disposal records", e);
			throw e;
		}
		return List.of();
	}

	/**
	 * Get disposal record by ID
	 */
	public DisposalRecord getDisposalRecordById(String disposalId) {
		try {
			Optional<DisposalRecord> optional = disposalRecordRepository.findById(disposalId);
			return optional.orElse(null);
		} catch (Exception e) {
			logger.error("Error retrieving disposal record", e);
			throw e;
		}
	}

	/**
	 * Get disposal history for an asset
	 */
	public List<DisposalRecord> getAssetDisposalHistory(String assetId) {
		try {
			return disposalRecordRepository.findByAssetIdOrderByDisposalDateDesc(assetId);
		} catch (Exception e) {
			logger.error("Error retrieving asset disposal history", e);
			throw e;
		}
	}

	/**
	 * Update disposal record
	 */
	public DisposalRecord updateDisposalRecord(DisposalRecord disposalRecord) {
		try {
			Optional<DisposalRecord> optional = disposalRecordRepository.findById(disposalRecord.getDisposalId());
			if (optional.isPresent()) {
				DisposalRecord existing = optional.get();
				
				// Update fields
				existing.setDisposalMethodId(disposalRecord.getDisposalMethodId());
				existing.setDisposalDate(disposalRecord.getDisposalDate());
				existing.setDisposalStatus(disposalRecord.getDisposalStatus());
				existing.setDisposedTo(disposalRecord.getDisposedTo());
				existing.setRecoveredValue(disposalRecord.getRecoveredValue());
				existing.setEstimatedValue(disposalRecord.getEstimatedValue());
				existing.setNotes(disposalRecord.getNotes());
				
				// Auction-specific fields
				existing.setAuctionId(disposalRecord.getAuctionId());
				existing.setLotId(disposalRecord.getLotId());
				existing.setWinningBidderId(disposalRecord.getWinningBidderId());
				existing.setWinningBidAmount(disposalRecord.getWinningBidAmount());
				
				// Transfer-specific fields
				existing.setTransferTo(disposalRecord.getTransferTo());
				existing.setTransferReason(disposalRecord.getTransferReason());
				
				// Destruction-specific fields
				existing.setDestructionMethod(disposalRecord.getDestructionMethod());
				existing.setDestructionWitness(disposalRecord.getDestructionWitness());
				existing.setDestructionCertificate(disposalRecord.getDestructionCertificate());
				
				// Recalculate variance
				if (existing.getRecoveredValue() != null && existing.getEstimatedValue() != null) {
					BigDecimal variance = existing.getRecoveredValue().subtract(existing.getEstimatedValue());
					existing.setVariance(variance);
				}
				
				CommonUtil.setModifiedOn(existing);
				return disposalRecordRepository.save(existing);
			}
		} catch (Exception e) {
			logger.error("Error updating disposal record", e);
			throw e;
		}
		return null;
	}

	/**
	 * Update disposal status
	 */
	public DisposalRecord updateDisposalStatus(String disposalId, String status) {
		try {
			Optional<DisposalRecord> optional = disposalRecordRepository.findById(disposalId);
			if (optional.isPresent()) {
				DisposalRecord existing = optional.get();
				existing.setDisposalStatus(status);
				CommonUtil.setModifiedOn(existing);
				
				// If status is COMPLETED, update asset status
				if ("COMPLETED".equals(status)) {
					updateAssetStatus(existing.getAssetId(), "DISPOSED");
				}
				
				return disposalRecordRepository.save(existing);
			}
		} catch (Exception e) {
			logger.error("Error updating disposal status", e);
			throw e;
		}
		return null;
	}

	/**
	 * Record disposal outcome (complete disposal)
	 */
	public DisposalRecord recordDisposalOutcome(String disposalId, BigDecimal recoveredValue, String disposedTo, String notes) {
		try {
			Optional<DisposalRecord> optional = disposalRecordRepository.findById(disposalId);
			if (optional.isPresent()) {
				DisposalRecord existing = optional.get();
				existing.setRecoveredValue(recoveredValue);
				existing.setDisposedTo(disposedTo);
				existing.setNotes(notes);
				existing.setDisposalStatus("COMPLETED");
				
				// Recalculate variance
				if (existing.getEstimatedValue() != null && recoveredValue != null) {
					BigDecimal variance = recoveredValue.subtract(existing.getEstimatedValue());
					existing.setVariance(variance);
				}
				
				CommonUtil.setModifiedOn(existing);
				
				// Update asset status to DISPOSED
				updateAssetStatus(existing.getAssetId(), "DISPOSED");
				
				return disposalRecordRepository.save(existing);
			}
		} catch (Exception e) {
			logger.error("Error recording disposal outcome", e);
			throw e;
		}
		return null;
	}

	/**
	 * Generate disposal certificate
	 */
	public DisposalCertificate generateCertificate(String disposalId, String certificateType) {
		try {
			Optional<DisposalRecord> optional = disposalRecordRepository.findById(disposalId);
			if (optional.isPresent()) {
				DisposalRecord disposalRecord = optional.get();
				User user = userRepository.findByEmail(SecurityUtil.getUserName());
				
				if (user != null) {
					DisposalCertificate certificate = new DisposalCertificate();
					
					certificate.setDisposalId(disposalId);
					certificate.setCertificateId(CommonUtil.getID("CERT", certificateRepository.count()));
					certificate.setCertificateType(certificateType != null ? certificateType : "DISPOSAL");
					certificate.setIssuedDate(new Date());
					certificate.setIssuedBy(user.getEmail());
					certificate.setStatus("ISSUED");
					
					// Generate certificate number
					String certNumber = "CERT-" + disposalRecord.getDisposalId().substring(0, 8) + "-" + new Date().getTime();
					certificate.setCertificateNumber(certNumber);
					
					CommonUtil.setCreatedOn(certificate);
					DisposalCertificate saved = certificateRepository.save(certificate);
					
					// Update disposal record with certificate info
					disposalRecord.setCertificationNumber(certNumber);
					disposalRecord.setCertifiedBy(user.getEmail());
					disposalRecord.setCertificationDate(new Date());
					disposalRecord.setCertificateDocumentId(saved.getCertificateId());
					CommonUtil.setModifiedOn(disposalRecord);
					disposalRecordRepository.save(disposalRecord);
					
					return saved;
				}
			}
		} catch (Exception e) {
			logger.error("Error generating certificate", e);
			throw e;
		}
		return null;
	}

	/**
	 * Get certificate for disposal record
	 */
	public DisposalCertificate getCertificate(String disposalId) {
		try {
			List<DisposalCertificate> certificates = certificateRepository.findByDisposalIdAndStatus(disposalId, "ISSUED");
			if (!certificates.isEmpty()) {
				return certificates.get(0);
			}
		} catch (Exception e) {
			logger.error("Error retrieving certificate", e);
			throw e;
		}
		return null;
	}

	/**
	 * Update asset lifecycle status
	 */
	private void updateAssetStatus(String assetId, String status) {
		try {
			Optional<Asset> assetOptional = assetRepository.findById(assetId);
			if (assetOptional.isPresent()) {
				Asset asset = assetOptional.get();
				asset.setLifecycleStatus(status);
				if ("DISPOSED".equals(status)) {
					asset.setDisposedDate(new Date());
				}
				assetRepository.save(asset);
			}
		} catch (Exception e) {
			logger.error("Error updating asset status", e);
			// Don't throw - asset update failure shouldn't fail disposal record update
		}
	}

	/**
	 * Complete disposal (mark as completed and update asset)
	 */
	public DisposalRecord completeDisposal(String disposalId) {
		try {
			Optional<DisposalRecord> optional = disposalRecordRepository.findById(disposalId);
			if (optional.isPresent()) {
				DisposalRecord existing = optional.get();
				existing.setDisposalStatus("COMPLETED");
				CommonUtil.setModifiedOn(existing);
				
				// Update asset status
				updateAssetStatus(existing.getAssetId(), "DISPOSED");
				
				return disposalRecordRepository.save(existing);
			}
		} catch (Exception e) {
			logger.error("Error completing disposal", e);
			throw e;
		}
		return null;
	}

}
