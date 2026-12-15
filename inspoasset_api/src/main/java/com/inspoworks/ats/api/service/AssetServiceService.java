package com.inspoworks.ats.api.service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.service.InspectionScheduleService;
import com.inspoworks.ats.api.model.AssetService;
import com.inspoworks.ats.api.repository.AssetServiceRepository;
import com.inspoworks.ats.api.security.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;
import java.util.Calendar;
import java.util.Date;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
@Service
public class AssetServiceService {

    private static final Logger logger = LogManager.getLogger(AssetServiceService.class);

    private final AssetServiceRepository assetServiceRepository;
	@Autowired
	private UserRepository userRepository;
    
    public AssetServiceService(AssetServiceRepository assetServiceRepository) {
        this.assetServiceRepository = assetServiceRepository;
    }

    // public AssetService create(AssetService assetService) {
    //     if (assetService.getServiceId() == null || assetService.getServiceId().isBlank()) {
    //         assetService.setServiceId("SVC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    //     }
    //     return assetServiceRepository.save(assetService);
    // }
    public Result<AssetService> create(AssetService assetService) {
    Result<AssetService> result = new Result<>();
    try {
       
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            return result;
        }

        assetService.setServiceId(
            CommonUtil.getID("SVC", assetServiceRepository.count())
        );

        assetService.setActive(
            assetService.getActive() != null ? assetService.getActive() : true
        );

        Date now = new Date();
        if (assetService.getServiceDate() == null) {
            assetService.setServiceDate(now);
        }
     
        String freq = assetService.getFrequency() != null
            ? assetService.getFrequency()
            : assetService.getServiceTypeId();
            assetService.setFrequency(freq); 

        // assetService.setNextDueDate(
        //     computeNextDue(assetService.getServiceDate(), freq)
        // );

      
        CommonUtil.setCreatedOn(assetService);
        assetService.setCreatedBy(user.getUserId());
        assetService.setModifiedBy(user.getUserId());

  
        assetServiceRepository.save(assetService);
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage(StringIteration.SUCCESSFULLYCREATED);
        result.setData(assetService);

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        logger.error("Error creating asset service", e);
    }
    return result;
}

    private Date computeNextDue(Date from, String frequency) {
    Calendar cal = Calendar.getInstance();
    cal.setTime(from);
    if (frequency == null) return null;

    switch (frequency.toLowerCase()) {
        case "daily":   cal.add(Calendar.DAY_OF_MONTH, 1);  break;
        case "weekly":  cal.add(Calendar.WEEK_OF_YEAR, 1);  break;
        case "monthly": cal.add(Calendar.MONTH, 1);         break;
        case "yearly":  cal.add(Calendar.YEAR, 1);          break;
        default:        return null;
    }
    return cal.getTime();
}
    public List<AssetService> findAll() {
        return assetServiceRepository.findAll();
    }

    public List<AssetService> findByAssetId(String assetId) {
        return assetServiceRepository.findByAssetId(assetId);
    }

    public AssetService findById(String serviceId) {
        return assetServiceRepository.findById(serviceId).orElse(null);
    }

   public Result<AssetService> update(AssetService assetService) {
    Result<AssetService> result = new Result<>();
    try {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            return result;
        }

        String freq = assetService.getFrequency() != null
            ? assetService.getFrequency()
            : assetService.getServiceTypeId();

        Date serviceDate = assetService.getServiceDate() != null
            ? assetService.getServiceDate()
            : new Date();

        assetService.setNextDueDate(computeNextDue(serviceDate, freq));

        CommonUtil.setModifiedOn(assetService);
        assetService.setModifiedBy(user.getUserId());

        assetServiceRepository.save(assetService);
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
        result.setData(assetService);

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        logger.error("Error updating asset service", e);
    }
    return result;
}

    // public void delete(String serviceId) {
    //     assetServiceRepository.deleteById(serviceId);
    // }
    public void delete(String serviceId) {
    AssetService assetService = assetServiceRepository.findById(serviceId).orElse(null);
    if (assetService != null) {
        assetService.setStatus("Inactive");
        assetServiceRepository.save(assetService);
    }
}
}