package com.inspoworks.ats.api.quality.service;


import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.CheckPoint;
import com.inspoworks.ats.api.quality.repository.CheckPointRepository;
import com.inspoworks.ats.api.quality.repository.ProductRulesRepository;
import com.inspoworks.ats.api.quantity.model.CheckPointSummary;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.time.LocalDateTime;
import java.time.LocalDate;

@Service
public class CheckPointService {
    private Logger logger = LogManager.getLogger(CheckPointService.class);
    @Autowired
    private CheckPointRepository checkPointRepository;

      @Autowired
    private  ProductRulesRepository productRulesRepository;

 
    public List<CheckPoint> getAll() {
        return checkPointRepository.findAllActive();
    }

    public Optional<CheckPoint> getById(Integer id) {
        return checkPointRepository.findById(id);
    }

    public Result<CheckPoint> save(CheckPoint checkPoint) {
    	Result<CheckPoint> result = new Result<CheckPoint>();
    	Optional<CheckPoint> optional=checkPointRepository.findByName(checkPoint.getName());
    	if(optional.isPresent()) {
    		result.setCode("9999");
    		result.setMessage("This CheckPoint name is already created");
    		return result;
    	}
    	Optional<CheckPoint> optional1=checkPointRepository.findByCode(checkPoint.getCode());
    	if(optional1.isPresent()) {
    		result.setCode("9999");
    		result.setMessage("This CheckPoint code is already created");
    		return result;
    	}
    	CommonUtil.setCreatedOn(checkPoint);
    	checkPointRepository.save(checkPoint);
    	result.setCode("0000");
		result.setMessage("Successfully created");
		return result;
    }

    public Result<CheckPoint> update(CheckPoint request) {
    	Result<CheckPoint> result = new Result<CheckPoint>();
        CheckPoint checkPoint = checkPointRepository.findById(request.getId())
                .orElseThrow(() -> new RuntimeException("CheckPoint not found with id: " + request.getId()));

        checkPoint.setCode(request.getCode());
        checkPoint.setName(request.getName());
        checkPoint.setRemarks(request.getRemarks());
        checkPoint.setUnit(request.getUnit());
        checkPoint.setInspectionType(request.getInspectionType());
        checkPoint.setStatus(request.getStatus());
        CommonUtil.setModifiedOn(checkPoint);
        checkPointRepository.save(checkPoint);
    	result.setCode("0000");
		result.setMessage("Successfully updated");
		return result;
    }

   
// 	public Result<CheckPoint> delete(Integer id) {
//     Result<CheckPoint> result = new Result<>();
//     try {
//         CheckPoint checkPoint = checkPointRepository.findById(id)
//                 .orElseThrow(() -> new RuntimeException("CheckPoint not found with id: " + id));

//         checkPoint.setStatus("INACTIVE");
//         checkPointRepository.save(checkPoint);

//         result.setCode("0000");
//         result.setMessage("CheckPoint deleted successfully.");
//         result.setData(checkPoint);

//     } catch (Exception e) {
//         result.setCode("9999");
//         result.setMessage(e.getMessage());
//         logger.error("Error deleting checkpoint: ", e);
//     }
//     return result;
// }
public Result<CheckPoint> delete(Integer id) {
    Result<CheckPoint> result = new Result<>();
    try {
        CheckPoint checkPoint = checkPointRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("CheckPoint not found with id: " + id));

        boolean hasRules = productRulesRepository.existsByCheckPoint(checkPoint.getCode());

        if (hasRules) {
            result.setCode("9999");
            result.setMessage("Cannot delete checkpoint. It is associated with existing product rules.");
            return result;
        }

        checkPointRepository.delete(checkPoint);

        result.setCode("0000");
        result.setMessage("CheckPoint deleted successfully.");
        result.setData(checkPoint);

    } catch (Exception e) {
        result.setCode("9999");
        result.setMessage(e.getMessage());
        logger.error("Error deleting checkpoint: ", e);
    }
    return result;
}
	
	public Page<CheckPoint> pageData(PageRequestData d) {
    Pageable pageable = PageRequest.of(d.getPage(), d.getSize());

    String search = (d.getSearch() != null && !d.getSearch().isEmpty())
                    ? d.getSearch().toLowerCase() : null;

    String status = (d.getStatus() != null && !d.getStatus().isEmpty())
                    ? d.getStatus() : null;

    LocalDateTime startDate = null;
    LocalDateTime endDate   = null;
    try {
        if (d.getStartDate() != null && !d.getStartDate().isEmpty())
            startDate = LocalDate.parse(d.getStartDate()).atStartOfDay();
        if (d.getEndDate() != null && !d.getEndDate().isEmpty())
            endDate = LocalDate.parse(d.getEndDate()).atTime(23, 59, 59);
    } catch (Exception e) {
        logger.warn("Invalid date: {}", e.getMessage());
    }

//    return checkPointRepository.findByFilters(search, status, startDate, endDate, pageable);
    return checkPointRepository.findByFilters1(search, status,pageable);
}
	public CheckPointSummary count() {
		// TODO Auto-generated method stub
		CheckPointSummary summary =new CheckPointSummary();
		summary.setActiveCount(checkPointRepository.findAllActiveCount());
		summary.setInactiveCount(checkPointRepository.findAllInActiveCount());
		summary.setTotalCount(checkPointRepository.findAllCount());
		return summary;
	}
}
