package com.inspoworks.ats.api.masters.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.util.CollectionUtils;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.service.ExpiryNotificationService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Insurance;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.masters.model.InsuranceAssetMapping;
import com.inspoworks.ats.api.masters.repository.InsuranceAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.InsuranceRepository;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import java.util.Collections;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.time.LocalDate;
import jakarta.persistence.criteria.Predicate;


@Component
public class InsuranceService implements BaseService<Insurance, String> {

	private Logger logger = LogManager.getLogger(InsuranceService.class);

	@Autowired
	private InsuranceRepository insuranceRepository;
    @Autowired
	private InsuranceAssetMappingRepository mappingRepository;

	@Autowired
	private UserRepository repository; 
	@Autowired
	private InsuranceAssetMappingRepository assetMappingRepository;

	@Autowired
	private AssetRepository assetRepository;

	@Autowired
	private ExpiryNotificationService expiryNotificationService;

	@Override
	public List<Insurance> findAll() {
		try {
			return insuranceRepository.findAll();
		} catch (Exception e) {
			logger.error("", e);
		}
		return Collections.emptyList();
	}

	@Override
	public Insurance findById(String id) {
		try {
			Optional<Insurance> optional = insuranceRepository.findById(id);
			if (optional.isPresent()) {
				return optional.get();
			}

		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Result<Insurance> create(Insurance t) {
		Result<Insurance> result = new Result<>();
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				 if (insuranceRepository.existsByPolicyNo(t.getPolicyNo())) {
                
                Insurance existing = insuranceRepository.findByPolicyNo(t.getPolicyNo());
                result.setCode("1112");
                result.setMessage("Policy number already exists.");
                result.setData(t); 
                return result;
            }
            String newId = generateUniqueInsuranceId();
            t.setInsuranceId(newId);
				// t.setInsuranceId(CommonUtil.getID("INS", insuranceRepository.count()));
				CommonUtil.setCreatedOn(t);
				insuranceRepository.save(t);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(t);
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}
private String generateUniqueInsuranceId() {
    List<String> ids = insuranceRepository.findAllInsuranceIdsSorted();

    if (ids == null || ids.isEmpty()) {
        return "INS001";
    }

    int maxNumber = 0;
    for (String id : ids) {
        try {
            
            int num = Integer.parseInt(id.replace("INS", "").trim());
            if (num > maxNumber) {
                maxNumber = num;
            }
        } catch (NumberFormatException e) {
           
        }
    }

    String newId;
    do {
        maxNumber++;
        newId = String.format("INS%03d", maxNumber); 
    } while (insuranceRepository.existsById(newId));  

    return newId;
}
	@Override
	public Result<Insurance> update(Insurance t) {
		Result<Insurance> result = new Result<>();
		try {
			Optional<Insurance> optional = insuranceRepository.findById(t.getInsuranceId());
			if (optional.isPresent()) {
				Insurance insurance = optional.get();
				insurance.setName(t.getName());

				insurance.setDescription(t.getDescription());
				insurance.setEmail(t.getEmail());
				insurance.setPhoneNo(t.getPhoneNo());
				insurance.setInsuranceCompany(t.getInsuranceCompany());
				insurance.setStatus(t.getStatus());

				insurance.setStartDate(t.getStartDate());
				// if (t.getEndDate() != null && !t.getEndDate().equals(insurance.getEndDate())) {
                // insurance.setExpiryNotified(false);
           		//  }
				boolean endDateChanged = t.getEndDate() != null
                    && !t.getEndDate().equals(insurance.getEndDate());

            boolean reminderChanged = t.getRenewalReminderDays() != null
                    && !t.getRenewalReminderDays().equals(insurance.getRenewalReminderDays());

            if (endDateChanged || reminderChanged) {
                insurance.setExpiryNotified(false);
                logger.info("Insurance {} expiryNotified reset to false (endDateChanged={}, reminderChanged={})",
                        insurance.getInsuranceId(), endDateChanged, reminderChanged);
            }
				insurance.setEndDate(t.getEndDate());

				insurance.setPolicyNo(t.getPolicyNo());

				insurance.setLimits(t.getLimits());
				insurance.setCoverage(t.getCoverage());
				insurance.setDeductible(t.getDeductible());
				insurance.setPremium(t.getPremium());
				insurance.setRenewalReminderDays(t.getRenewalReminderDays());

				 if (insuranceRepository.existsByPolicyNoAndInsuranceIdNot(
                    t.getPolicyNo(), t.getInsuranceId())) {
                result.setCode("1112");
                result.setMessage("Policy number already exists.");
                return result;
            }
				CommonUtil.setModifiedOn(insurance);

				insuranceRepository.save(insurance);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(insurance);
			}

		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public Result<InsuranceAssetMapping> updateInsuranceAssets(InsuranceAssetMapping insuranceAssetMapping) {
		Result<InsuranceAssetMapping> result = new Result<>();
		try {
			insuranceAssetMapping.setId(CommonUtil.getID());
			InsuranceAssetMapping assetMapping =    mappingRepository.save(insuranceAssetMapping);
			result.setCode("0000");
			result.setMessage(StringIteration.SUCCESSFULLYCREATED);
			result.setData(assetMapping);
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public Result<InsuranceAssetMapping> removeInsuranceAssets(List<InsuranceAssetMapping> insuranceAssetMappings) {
		Result<InsuranceAssetMapping> result = new Result<>();
		try {
			if(insuranceAssetMappings != null && insuranceAssetMappings.isEmpty()) {
				for (InsuranceAssetMapping insuranceAssetMapping2 : insuranceAssetMappings) {
					mappingRepository.delete(insuranceAssetMapping2);
				}
				result.setCode("0000");
				result.setMessage("Insurence successfully removed");
			}else{
				result.setCode("1111");
				result.setMessage("List not to be empty");
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<Insurance> delete(String id) {
		Result<Insurance> result = new Result<>();
		try {
			Optional<Insurance> optional = insuranceRepository.findById(id);
			
			if (optional.isPresent()) {
				Insurance insurance = optional.get();
				 boolean isMapped = assetMappingRepository.existsByInsuranceId(id);
            if (isMapped) {
                result.setCode("1111");
                result.setMessage("Cannot delete. This insurance is linked to one or more assets.");
                result.setData(null);
                return result;
            }
				insurance.setStatus("INACTIVE");
				insuranceRepository.save(insurance);

				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYDELETED);
				result.setData(insurance);
			} else {
				result.setCode("1111");
				result.setMessage("Insurance not found");
			}

		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public Result<InsuranceAssetMapping> insuranceMapping(InsuranceAssetMapping t) {
		Result<InsuranceAssetMapping> result = new Result<>();
		try {
			t.setId(CommonUtil.getID());
			CommonUtil.setCreatedOn(t);
			assetMappingRepository.save(t);
			result.setCode("0000");
			result.setMessage(StringIteration.SUCCESSFULLYCREATED);
			result.setData(t);
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public List<Insurance> getInsuranceByAssetId(String assetId) {
		try {
			List<InsuranceAssetMapping> list = assetMappingRepository.findByAssetId(assetId);
			// mongoOperations.find(new Query(Criteria.where("assetId").is(assetId)),
			// InsuranceAssetMapping.class);
			System.err.println("list------->" + list);
			if (!list.isEmpty()) {
				List<Insurance> insurances = new ArrayList<>();
				for (InsuranceAssetMapping l : list) {
					Optional<Insurance> insurance = insuranceRepository.findById(l.getInsuranceId());
					System.err.println("insurance------->" + insurance);
					if (insurance.isPresent()) {
						insurances.add(insurance.get());
					}
				}
				return insurances;
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

public Result<Insurance> mapToAsset(String assetId, String insuranceId) {
    Result<Insurance> result = new Result<Insurance>();
    InsuranceAssetMapping assetMap = assetMappingRepository.findByInsuranceIdAndAssetId(insuranceId, assetId);

    if (assetMap != null) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(StringIteration.ALREADYEXIST);
        result.setData(null);
        return result;
    }

    assetMap = new InsuranceAssetMapping();
    assetMap.setId(ConfigUtil.generatePrimaryKey());
    assetMap.setAssetId(assetId);
    assetMap.setInsuranceId(insuranceId);
    assetMappingRepository.save(assetMap);

    // expiryNotificationService.checkAndNotifyOnMapping(insuranceId, assetId); 

    result.setCode(StringIteration.SUCCESS_CODE);
    result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
    result.setData(insuranceRepository.findById(insuranceId).orElse(null));
    return result;
}

	public Result<String> unmapFromAsset(String assetId, String insuranceId) {
    Result<String> result = new Result<>();
    try {
        InsuranceAssetMapping assetMap = assetMappingRepository
                .findByInsuranceIdAndAssetId(insuranceId, assetId);

        if (assetMap == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Mapping not found.");
            result.setData(null);
            return result;
        }

        assetMappingRepository.delete(assetMap);
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage("Insurance unlinked successfully.");
        result.setData(insuranceId);

    } catch (Exception e) {
        result.setCode("1111");
        logger.error("", e);
    }
    return result;
}
	
public void updateKey(Map<String, BiConsumer<Insurance, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("company",(Insurance, cell) -> Insurance.setInsuranceCompany(cell.getStringCellValue()));
		columnPropertyMapping.put("description",(Insurance, cell) -> Insurance.setDescription(cell.getStringCellValue()));
		columnPropertyMapping.put("policyNo",(Insurance, cell) -> Insurance.setPolicyNo(String.valueOf(cell.getNumericCellValue())));
		columnPropertyMapping.put("Premium", (Insurance, cell) -> Insurance.setPremium(cell.getStringCellValue()));
		columnPropertyMapping.put("Coverage", (Insurance, cell) -> Insurance.setCoverage(cell.getStringCellValue()));
		columnPropertyMapping.put("limits", (Insurance, cell) -> Insurance.setLimits(String.valueOf(cell.getNumericCellValue())));
		columnPropertyMapping.put("deductible", (Insurance, cell) -> Insurance.setDeductible(String.valueOf(cell.getNumericCellValue())));
		columnPropertyMapping.put("contactName", (Insurance, cell) -> Insurance.setName(cell.getStringCellValue()));
		columnPropertyMapping.put("contactNumber", (Insurance, cell) -> Insurance.setPhoneNo(String.valueOf(cell.getNumericCellValue())));
		columnPropertyMapping.put("contactEmail", (Insurance, cell) -> Insurance.setEmail(cell.getStringCellValue()));
		columnPropertyMapping.put("fromDate", (Insurance, cell) -> {Insurance.setStartDate(LocalDate.now());});
		columnPropertyMapping.put("toDate", (Insurance, cell) -> Insurance.setEndDate(LocalDate.now()));

	}

	// public <Tdata> Insurance updateBasedOnCellType(Insurance obj , Cell cell) {
	//
	//
	// if(cell.getCellType() == CellType.NUMERIC) {
	// obj.set
	// }
	// else if(cell.getCellType() == CellType.STRING){
	//
	// }
	// else if(cell.getCellType() == CellType.BOOLEAN) {
	//
	// }
	//
	//
	// return obj;
	// }

	public List<Insurance> fileReader(MultipartFile file, String sheetIndex) throws FileNotFoundException, IOException {
		User user = repository.findByEmail(SecurityUtil.getUserName());

		if (user != null) {

			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
			List<Insurance> insurances = new ArrayList<Insurance>();
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
			Map<String, BiConsumer<Insurance, Cell>> columnPropertyMapping = new HashMap<>();
			updateKey(columnPropertyMapping);

			int rowIndex = 0;
			for (Row row : sheet) {
				if (rowIndex == 0) {
					rowIndex++;
					continue;
				}
				Insurance insurance = new Insurance();
				for (Cell cell : row) {
					int columnIndex = cell.getColumnIndex();
					String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
					System.out.println(columnName);
					if (columnPropertyMapping.containsKey(columnName.trim())) {
						columnPropertyMapping.get(columnName.trim()).accept(insurance, cell);
						insurance.setCreatedOn(new Date());
					}
				}
				insurances.add(insurance);
				rowIndex++;
			}
			fileInputStream.close();
			workbook.close();

			if (!CollectionUtils.isNullOrEmpty(insurances)) {
				insurances.forEach(insurance -> {
					insuranceRepository.save(insurance);
				});
			}
			return insurances;
		}
		return new ArrayList<Insurance>();
	}

	private File convertMultiPartToFile(MultipartFile file) throws IOException {
		File convFile = new File(file.getOriginalFilename());
		FileOutputStream fos = new FileOutputStream(convFile);
		fos.write(file.getBytes());
		fos.close();
		return convFile;
	}


public Page<Insurance> insurancePagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(t.getPage(), t.getSize());

    String search = (t.getSearch() != null && !t.getSearch().isEmpty())
                    ? t.getSearch().toLowerCase() : null;
    String status = (t.getStatus() != null && !t.getStatus().isEmpty())
                    ? t.getStatus() : null;

    LocalDateTime startDate = null;
    LocalDateTime endDate   = null;
    try {
        if (t.getStartDate() != null && !t.getStartDate().isEmpty())
            startDate = LocalDate.parse(t.getStartDate()).atStartOfDay();
        if (t.getEndDate() != null && !t.getEndDate().isEmpty())
            endDate = LocalDate.parse(t.getEndDate()).atTime(23, 59, 59);
    } catch (Exception e) {
        logger.warn("Invalid date: {}", e.getMessage());
    }

    return insuranceRepository.findByFilters(search, status, startDate, endDate, pageable);
}
	public List<Insurance> findActiveInsurances() {
    return insuranceRepository.findByStatusIgnoreCase("active");
}

public Result<List<Asset>> getAssetsByInsuranceId(String insuranceId) {
    Result<List<Asset>> result = new Result<>();
    try {
        List<InsuranceAssetMapping> mappings = assetMappingRepository.findAllByInsuranceId(insuranceId);

        if (mappings.isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("No assets mapped to this insurance.");
            result.setData(null);
            return result;
        }

        List<String> assetIds = mappings.stream()
                .map(InsuranceAssetMapping::getAssetId)
                .collect(Collectors.toList());

        List<Asset> assets = assetRepository.findAllById(assetIds);

        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage("Fetched successfully");
        result.setData(assets);
    } catch (Exception e) {
        result.setCode("1111");
        logger.error("", e);
    }
    return result;
}
}
