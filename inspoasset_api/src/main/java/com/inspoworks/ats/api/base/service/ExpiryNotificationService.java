package com.inspoworks.ats.api.base.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.masters.model.Contract;
import com.inspoworks.ats.api.masters.model.ContractAssetMapping;
import com.inspoworks.ats.api.masters.model.Insurance;
import com.inspoworks.ats.api.masters.model.InsuranceAssetMapping;
import com.inspoworks.ats.api.masters.model.Warranty;
import com.inspoworks.ats.api.masters.repository.ContractAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.ContractRepository;
import com.inspoworks.ats.api.masters.repository.InsuranceAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.InsuranceRepository;
import com.inspoworks.ats.api.masters.repository.WarrantyRepository;
import com.inspoworks.ats.api.websockect.WebSocketNotificationService;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;

@Service
public class ExpiryNotificationService {

    @Autowired
    private UserRepository userRepository;

    private static final Logger logger = LoggerFactory.getLogger(ExpiryNotificationService.class);

    private static final int DEFAULT_WARN_DAYS = 30;

    private final WarrantyRepository warrantyRepository;
    private final InsuranceRepository insuranceRepository;
    private final ContractRepository contractRepository;
    private final AssetRepository assetRepository;
    private final InsuranceAssetMappingRepository insuranceAssetMappingRepository;
    private final WebSocketNotificationService webSocketNotificationService;
    private final ContractAssetMappingRepository contractAssetMappingRepository;

    public ExpiryNotificationService(
            WarrantyRepository warrantyRepository,
            InsuranceRepository insuranceRepository,
            ContractRepository contractRepository,
            AssetRepository assetRepository,
            InsuranceAssetMappingRepository insuranceAssetMappingRepository,
            ContractAssetMappingRepository contractAssetMappingRepository,
            WebSocketNotificationService webSocketNotificationService) {
        this.warrantyRepository = warrantyRepository;
        this.insuranceRepository = insuranceRepository;
        this.contractRepository = contractRepository;
        this.assetRepository = assetRepository;
        this.insuranceAssetMappingRepository = insuranceAssetMappingRepository;
        this.contractAssetMappingRepository = contractAssetMappingRepository;
        this.webSocketNotificationService = webSocketNotificationService;
    }

    @Scheduled(cron = "0 */1 * * * ?")
    public void checkAllExpiries() {
        checkWarrantyExpiry();
        checkInsuranceExpiry();
        checkContractExpiry();
    }

    private void checkWarrantyExpiry() {
        try {
            LocalDate today = LocalDate.now();
            List<Warranty> candidates = warrantyRepository.findByExpiryNotifiedFalse();
            if (candidates.isEmpty()) return;

            for (Warranty w : candidates) {
                if (w.getExpiryDate() == null) continue;

                LocalDate expiryDate = w.getExpiryDate().toLocalDate();
                long daysLeft = ChronoUnit.DAYS.between(today, expiryDate);

               
                int reminderDays = w.getRenewalReminderDays() != null
                        ? w.getRenewalReminderDays() : DEFAULT_WARN_DAYS;

                if (daysLeft > reminderDays) continue;

                String assetName = getAssetName(w.getAssetId());
                String status = daysLeft < 0 ? "expired on " : "expires on ";
                String msg = "Warranty '" + w.getWarrantyName() + "' (" + w.getWarrantyNumber()
                        + ") for asset: " + assetName + " | " + status + expiryDate;

                String targetUserId = resolveUserId(w.getCreatedBy());
                webSocketNotificationService.notifyExpiry("WARRANTY_EXPIRING", msg, w.getAssetId(), targetUserId, w.getWarrantyId());

                w.setExpiryNotified(true);
                warrantyRepository.save(w);
            }
        } catch (Exception e) {
            logger.error("Error while checking warranty expiry", e);
        }
    }

    public void checkAndNotifyOnWarrantyCreate(String warrantyId) {
    warrantyRepository.findById(warrantyId).ifPresent(w -> {
        if (w.getExpiryDate() == null || w.isExpiryNotified()) return;

        LocalDate today = LocalDate.now();
        LocalDate expiryDate = w.getExpiryDate().toLocalDate();
        long daysLeft = ChronoUnit.DAYS.between(today, expiryDate);

        int reminderDays = w.getRenewalReminderDays() != null
                ? w.getRenewalReminderDays() : DEFAULT_WARN_DAYS;

        if (daysLeft > reminderDays) return; 

        String assetName = getAssetName(w.getAssetId());
        String status = daysLeft < 0 ? "expired on " : "expires on ";
        String msg = "Warranty '" + w.getWarrantyName() + "' (" + w.getWarrantyNumber()
                + ") for asset: " + assetName + " | " + status + expiryDate;

        webSocketNotificationService.notifyExpiry(
                "WARRANTY_EXPIRING", msg, w.getAssetId(), resolveUserId(w.getCreatedBy()), w.getWarrantyId(),null);

        w.setExpiryNotified(true);
        warrantyRepository.save(w);
    });
}
  
// private void checkInsuranceExpiry() {
//     try {
//         LocalDate today = LocalDate.now();
//         List<Insurance> candidates = insuranceRepository.findByEndDateIsNotNull(); 
//         if (candidates.isEmpty()) return;

//         for (Insurance ins : candidates) {
//             long daysLeft = ChronoUnit.DAYS.between(today, ins.getEndDate());
//             int reminderDays = ins.getRenewalReminderDays() != null
//                     ? ins.getRenewalReminderDays() : DEFAULT_WARN_DAYS;

//             if (daysLeft > reminderDays) continue; 

//             String status = daysLeft < 0 ? "expired on " : "expires on ";
//             String targetUserId = resolveUserId(ins.getCreatedBy());

//             List<InsuranceAssetMapping> mappings =
//                     insuranceAssetMappingRepository.findAllByInsuranceIdAndExpiryNotifiedFalse(ins.getInsuranceId());

//             for (InsuranceAssetMapping mapping : mappings) {
//                 String assetName = getAssetName(mapping.getAssetId());
//                 String msg = "Insurance policy '" + ins.getPolicyNo() + "' (" + ins.getInsuranceCompany()
//                         + ") for asset: " + assetName + " | " + status + ins.getEndDate();

//                 webSocketNotificationService.notifyExpiry(
//                         "INSURANCE_EXPIRING", msg, mapping.getAssetId(), targetUserId);

//                 mapping.setExpiryNotified(true);
//                 insuranceAssetMappingRepository.save(mapping);
//             }

    
//             if (insuranceAssetMappingRepository.countByInsuranceId(ins.getInsuranceId()) == 0
//                     && !ins.isExpiryNotified()) {
//                 String msg = "Insurance policy '" + ins.getPolicyNo() + "' (" + ins.getInsuranceCompany()
//                         + ") | " + status + ins.getEndDate();
//                 webSocketNotificationService.notifyExpiry("INSURANCE_EXPIRING", msg, null, targetUserId);
//                 ins.setExpiryNotified(true);
//                 insuranceRepository.save(ins);
//             }
//         }
//     } catch (Exception e) {
//         logger.error("Error while checking insurance expiry", e);
//     }
// }
// public void checkAndNotifyOnMapping(String insuranceId, String assetId) {
//     insuranceRepository.findById(insuranceId).ifPresent(ins -> {
//         if (ins.getEndDate() == null) return;

//         LocalDate today = LocalDate.now();
//         long daysLeft = ChronoUnit.DAYS.between(today, ins.getEndDate());
//         int reminderDays = ins.getRenewalReminderDays() != null
//                 ? ins.getRenewalReminderDays() : DEFAULT_WARN_DAYS;

//         if (daysLeft > reminderDays) return; 

//         InsuranceAssetMapping mapping =
//                 insuranceAssetMappingRepository.findByInsuranceIdAndAssetId(insuranceId, assetId);

//         if (mapping == null || mapping.isExpiryNotified()) return; 

//         String assetName = getAssetName(assetId);
//         String status = daysLeft < 0 ? "expired on " : "expires on ";
//         String msg = "Insurance policy '" + ins.getPolicyNo() + "' (" + ins.getInsuranceCompany()
//                 + ") for asset: " + assetName + " | " + status + ins.getEndDate();

//         webSocketNotificationService.notifyExpiry(
//                 "INSURANCE_EXPIRING", msg, assetId, resolveUserId(ins.getCreatedBy()));

//         mapping.setExpiryNotified(true);
//         insuranceAssetMappingRepository.save(mapping);
//     });
// }

// private void checkContractExpiry() {
//         try {
//             LocalDate today = LocalDate.now();
//             List<Contract> candidates = contractRepository.findByExpiryNotifiedFalse();
//             if (candidates.isEmpty()) return;

//             for (Contract c : candidates) {
//                 if (c.getToDate() == null) continue;

//                 LocalDate expiryDate = c.getToDate().toInstant()
//                         .atZone(ZoneId.systemDefault()).toLocalDate();
//                 long daysLeft = ChronoUnit.DAYS.between(today, expiryDate);
//                 int reminderDays = c.getRenewalReminderDays() != null
//                         ? c.getRenewalReminderDays() : DEFAULT_WARN_DAYS;

//                 if (daysLeft > reminderDays) continue;

//                 String status = daysLeft < 0 ? "expired on " : "expires on ";

//                 List<ContractAssetMapping> mappings =
//                         contractAssetMappingRepository.findAllByContractId(c.getId());

//                 String targetUserId = resolveUserId(c.getCreatedBy());

//                 if (mappings.isEmpty()) {
//                     String msg = "Contract '" + c.getName() + "' (" + c.getType()
//                             + ") with vendor: " + c.getVendor() + " | " + status + expiryDate;
//                     webSocketNotificationService.notifyExpiry("CONTRACT_EXPIRING", msg, null, targetUserId);
//                 } else {
//                     for (ContractAssetMapping mapping : mappings) {
//                         String assetName = getAssetName(mapping.getAssetId());
//                         String msg = "Contract '" + c.getName() + "' (" + c.getType()
//                                 + ") with vendor: " + c.getVendor() + " for asset: " + assetName
//                                 + " | " + status + expiryDate;
//                         webSocketNotificationService.notifyExpiry(
//                                 "CONTRACT_EXPIRING", msg, mapping.getAssetId(), targetUserId);
//                     }
//                 }

//                 c.setExpiryNotified(true);
//                 contractRepository.save(c);
//             }
//         } catch (Exception e) {
//             logger.error("Error while checking contract expiry", e);
//         }
//     }


private void checkInsuranceExpiry() {
    try {
        LocalDate today = LocalDate.now();
        List<Insurance> candidates = insuranceRepository.findByExpiryNotifiedFalse();
        logger.info(">>> checkInsuranceExpiry: found {} candidates", candidates.size());
        if (candidates.isEmpty()) return;

        for (Insurance ins : candidates) {
            if (ins.getEndDate() == null) continue;

            long daysLeft = ChronoUnit.DAYS.between(today, ins.getEndDate());
            int reminderDays = ins.getRenewalReminderDays() != null
                    ? ins.getRenewalReminderDays() : DEFAULT_WARN_DAYS;

            logger.info(">>> Insurance {} today={} endDate={} daysLeft={} reminderDays={}",
                    ins.getInsuranceId(), today, ins.getEndDate(), daysLeft, reminderDays);

            if (daysLeft > reminderDays) {
                logger.info(">>> Insurance {} SKIPPED (daysLeft {} > reminderDays {})",
                        ins.getInsuranceId(), daysLeft, reminderDays);
                continue;
            }

            String status = daysLeft < 0 ? "expired on " : "expires on ";
            String targetUserId = resolveUserId(ins.getCreatedBy());
            String transactionId = ins.getInsuranceId();

            String msg = "Insurance policy '" + ins.getPolicyNo() + "' (" + ins.getInsuranceCompany()
                    + ") | " + status + ins.getEndDate();

            try {
                webSocketNotificationService.notifyExpiry(
                        "INSURANCE_EXPIRING", msg, null, targetUserId, transactionId);
                logger.info(">>> notifyExpiry OK for insurance {}", ins.getInsuranceId());
            } catch (Exception notifyEx) {
                logger.error(">>> notifyExpiry FAILED for insurance {}", ins.getInsuranceId(), notifyEx);
                throw notifyEx;
            }

            ins.setExpiryNotified(true);
            insuranceRepository.save(ins);
            logger.info(">>> Insurance {} expiryNotified set to TRUE and saved", ins.getInsuranceId());
        }
    } catch (Exception e) {
        logger.error("Error while checking insurance expiry", e);
    }
}

public void checkAndNotifyOnMapping(String insuranceId, String assetId) {
    insuranceRepository.findById(insuranceId).ifPresent(ins -> {
        if (ins.getEndDate() == null) return;

        LocalDate today = LocalDate.now();
        long daysLeft = ChronoUnit.DAYS.between(today, ins.getEndDate());
        int reminderDays = ins.getRenewalReminderDays() != null
                ? ins.getRenewalReminderDays() : DEFAULT_WARN_DAYS;

        if (daysLeft > reminderDays) return;

        InsuranceAssetMapping mapping =
                insuranceAssetMappingRepository.findByInsuranceIdAndAssetId(insuranceId, assetId);

        if (mapping == null || mapping.isExpiryNotified()) return;

        String assetName = getAssetName(assetId);
        String status = daysLeft < 0 ? "expired on " : "expires on ";
        String msg = "Insurance policy '" + ins.getPolicyNo() + "' (" + ins.getInsuranceCompany()
                + ") for asset: " + assetName + " | " + status + ins.getEndDate();

        webSocketNotificationService.notifyExpiry(
                "INSURANCE_EXPIRING", msg, assetId, resolveUserId(ins.getCreatedBy()), ins.getInsuranceId());

        mapping.setExpiryNotified(true);
        insuranceAssetMappingRepository.save(mapping);
    });
}
private void checkContractExpiry() {
    try {
        LocalDate today = LocalDate.now();
        List<Contract> candidates = contractRepository.findByExpiryNotifiedFalse();
        logger.info(">>> checkContractExpiry: found {} candidates", candidates.size());
        if (candidates.isEmpty()) return;

        for (Contract c : candidates) {
            if (c.getToDate() == null) continue;

            LocalDate expiryDate = c.getToDate().toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDate();
            long daysLeft = ChronoUnit.DAYS.between(today, expiryDate);
            int reminderDays = c.getRenewalReminderDays() != null
                    ? c.getRenewalReminderDays() : DEFAULT_WARN_DAYS;

            logger.info(">>> Contract {} today={} expiryDate={} daysLeft={} reminderDays={}",
                    c.getId(), today, expiryDate, daysLeft, reminderDays);

            if (daysLeft > reminderDays) {
                logger.info(">>> Contract {} SKIPPED (daysLeft {} > reminderDays {})", c.getId(), daysLeft, reminderDays);
                continue;
            }

            String status = daysLeft < 0 ? "expired on " : "expires on ";
            String targetUserId = resolveUserId(c.getCreatedBy());
            String transactionId = c.getId();

            logger.info(">>> Contract {} targetUserId={} transactionId={}", c.getId(), targetUserId, transactionId);

            String msg = "Contract '" + c.getName() + "' (" + c.getType()
                    + ") with vendor: " + c.getVendor() + " | " + status + expiryDate;

            try {
                webSocketNotificationService.notifyExpiry(
                        "CONTRACT_EXPIRING", msg, null, targetUserId, transactionId);
                logger.info(">>> notifyExpiry OK for contract {}", c.getId());
            } catch (Exception notifyEx) {
                logger.error(">>> notifyExpiry FAILED for contract {}", c.getId(), notifyEx);
                throw notifyEx;
            }

            c.setExpiryNotified(true);
            contractRepository.save(c);
            logger.info(">>> Contract {} expiryNotified set to TRUE and saved", c.getId());
        }
    } catch (Exception e) {
        logger.error("Error while checking contract expiry", e);
    }
}

private String getAssetName(String assetId) {
        if (assetId == null) return "N/A";
        Optional<Asset> asset = assetRepository.findById(assetId);
        return asset.map(Asset::getAssetName).orElse(assetId);
    }

    private String resolveUserId(String createdByEmail) {
        if (createdByEmail == null) return null;
        return userRepository.email(createdByEmail)
                .map(User::getUserId)
                .orElse(null);
    }
}