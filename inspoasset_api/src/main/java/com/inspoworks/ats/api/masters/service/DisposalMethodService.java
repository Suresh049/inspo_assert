package com.inspoworks.ats.api.masters.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.commons.math3.stat.descriptive.summary.Product;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.DisposalMethod;
import com.inspoworks.ats.api.masters.repository.DisposalMethodRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
@Component
public class DisposalMethodService implements BaseCrudController<DisposalMethod, String> {
	private Logger logger = LogManager.getLogger(DisposalMethodService.class);

	@Autowired
	private DisposalMethodRepository disposalMethodRepository;

	@Autowired
	private UserRepository userRepository;

	@Override
	public Iterable<DisposalMethod> findAll() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<DisposalMethod> methods = disposalMethodRepository.findAll();
				if (!methods.isEmpty()) {
					return methods.stream()
							.sorted(Comparator.comparing(DisposalMethod::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error("Error finding all disposal methods", e);
		}
		return null;
	}

	@Override
	public DisposalMethod findById(String id) {
		try {
			Optional<DisposalMethod> optional = disposalMethodRepository.findById(id);
			if (optional.isPresent()) {
				return optional.get();
			}
		} catch (Exception e) {
			logger.error("Error finding disposal method by id: " + id, e);
		}
		return null;
	}

	@Override
	public Result<DisposalMethod> create(DisposalMethod t) {
		Result<DisposalMethod> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
			// 	 if (t.getMethodCode() == null || t.getMethodCode().trim().isEmpty()) {
            //     long count = disposalMethodRepository.count() + 1;
            //     t.setMethodCode("MC" + String.format("%03d", count)); 
            // }
			 if (t.getMethodCode() == null || t.getMethodCode().trim().isEmpty()) {
                String generatedCode;
                long counter = disposalMethodRepository.count() + 1;
                do {
                    generatedCode = "MC" + String.format("%03d", counter);
                    counter++;
                } while (!disposalMethodRepository.findByMethodCode(generatedCode).isEmpty());
                t.setMethodCode(generatedCode);
            }
				// Check for duplicate method code
				List<DisposalMethod> existingByCode = disposalMethodRepository.findByMethodCode(
						t.getMethodCode());
				if (!existingByCode.isEmpty()) {
					result.setCode("1111");
					result.setMessage("Disposal method with code already exists");
					return result;
				}

				// Check for duplicate method name
				List<DisposalMethod> existingByName = disposalMethodRepository.findByMethodName(t.getMethodName());
				if (!existingByName.isEmpty()) {
					result.setCode("1111");
					result.setMessage("Disposal method with name already exists");
					return result;
				}

				// t.setDisposalMethodId(CommonUtil.getID("DSM", disposalMethodRepository.count()));
				String generatedId;
				long idCounter = disposalMethodRepository.count() + 1;
				do {
					generatedId = CommonUtil.getID("DSM", idCounter);
					idCounter++;
				} while (disposalMethodRepository.existsById(generatedId));
                    t.setDisposalMethodId(generatedId);
				if (t.getStatus() == null || t.getStatus().isEmpty()) {
					t.setStatus("ACTIVE");
				}
				if (t.getIsActive() == null) {
					t.setIsActive(true);
				}
				CommonUtil.setCreatedOn(t);
				disposalMethodRepository.save(t);
				result.setCode("0000");
				result.setMessage("Successfully created");
				result.setData(t);
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error creating disposal method: " + e.getMessage());
			logger.error("Error creating disposal method", e);
		}
		return result;
	}

	@Override
	public Result<DisposalMethod> update(DisposalMethod t) {
		Result<DisposalMethod> result = new Result<>();
		try {
			Optional<DisposalMethod> optional = disposalMethodRepository.findById(t.getDisposalMethodId());
			if (optional.isPresent()) {
				DisposalMethod existing = optional.get();

				// Check for duplicate method code (excluding current record)
				List<DisposalMethod> existingByCode = disposalMethodRepository.findByMethodCode(t.getMethodCode());
				if (!existingByCode.isEmpty() && !existingByCode.get(0).getDisposalMethodId()
						.equals(t.getDisposalMethodId())) {
					result.setCode("1111");
					result.setMessage("Disposal method with code already exists");
					return result;
				}

				// Check for duplicate method name (excluding current record)
				List<DisposalMethod> existingByName = disposalMethodRepository.findByMethodName(t.getMethodName());
				if (!existingByName.isEmpty() && !existingByName.get(0).getDisposalMethodId()
						.equals(t.getDisposalMethodId())) {
					result.setCode("1111");
					result.setMessage("Disposal method with name already exists");
					return result;
				}

				existing.setMethodCode(t.getMethodCode());
				existing.setMethodName(t.getMethodName());
				existing.setDescription(t.getDescription());
				existing.setIsActive(t.getIsActive());
				existing.setRequiresApproval(t.getRequiresApproval());
				existing.setRequiresCertification(t.getRequiresCertification());
				existing.setAllowedLegalStatuses(t.getAllowedLegalStatuses());
				existing.setStatus(t.getStatus());
				CommonUtil.setModifiedOn(existing);
				disposalMethodRepository.save(existing);
				result.setCode("0000");
				result.setMessage("Successfully updated");
				result.setData(existing);
			} else {
				result.setCode("1111");
				result.setMessage("Disposal method not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error updating disposal method: " + e.getMessage());
			logger.error("Error updating disposal method", e);
		}
		return result;
	}

	@Override
	public Result<DisposalMethod> delete(String id) {
		Result<DisposalMethod> result = new Result<>();
		try {
			Optional<DisposalMethod> optional = disposalMethodRepository.findById(id);
			if (optional.isPresent()) {
				disposalMethodRepository.deleteById(id);
				result.setCode("0000");
				result.setMessage("Successfully deleted");
			} else {
				result.setCode("1111");
				result.setMessage("Disposal method not found");
			}
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage("Error deleting disposal method: " + e.getMessage());
			logger.error("Error deleting disposal method", e);
		}
		return result;
	}

	public List<DisposalMethod> findByOrgIdAndIsActive(Boolean isActive) {
		return disposalMethodRepository.findByIsActive(isActive);
	}

	public Page<DisposalMethod> search( String search, Pageable pageable) {
	    return disposalMethodRepository.search(search, pageable);
	}

	public Result<Object> fileReader(MultipartFile file, String sheetIndex) throws IOException {
		Result<Object> result = new Result<Object>();
		 Workbook workbook = WorkbookFactory.create(file.getInputStream());
	        Sheet sheet = workbook.getSheetAt(0);
	        if (sheet.getLastRowNum() < 1) {
				result.setCode(StringIteration.ERROR_CODE3);
				result.setMessage("No data found in the Excel sheet");
				return result;
			}
	        Iterator<Row> rows = sheet.iterator();
            //row empty excel sheet emty error
	        List<DisposalMethod> list = new ArrayList<>();

	        // Skip header
	        if (rows.hasNext()) rows.next();

	        while (rows.hasNext()) {
	            Row row = rows.next();

	            DisposalMethod dm = new DisposalMethod();

	            dm.setMethodCode(getCellValue(row.getCell(0)));
	            dm.setMethodName(getCellValue(row.getCell(1)));
	            dm.setDescription(getCellValue(row.getCell(2)));
	            dm.setIsActive(Boolean.valueOf(getCellValue(row.getCell(3))));
	            dm.setRequiresApproval(Boolean.valueOf(getCellValue(row.getCell(4))));
	            dm.setRequiresCertification(Boolean.valueOf(getCellValue(row.getCell(5))));
	            dm.setAllowedLegalStatuses(getCellValue(row.getCell(6))); // JSON string
	            dm.setStatus(getCellValue(row.getCell(7)));

	            list.add(dm);
	        }
	        
	       
	        
	        List<String> methodCodes = list.stream()
	        	    .map(m -> m.getMethodCode().toLowerCase().trim())
	        	    .collect(Collectors.toList());
	        List<String> methodNames = list.stream()
	        	    .map(m -> m.getMethodName().toLowerCase().trim())
	        	    .collect(Collectors.toList());
          List<String> existingCodes= disposalMethodRepository.findExistingCodes(methodCodes);
          List<String> existingNames= disposalMethodRepository.findExistingNames(methodNames);
          if (!existingCodes.isEmpty()) {
        	  Set<String> existingSet = new HashSet<>(existingCodes);

        	  List<DisposalMethod> duplicateList = list.stream()
        	          .filter(dm -> existingSet.contains(dm.getMethodCode()))
        	          .collect(Collectors.toList());
              result.setCode("1001");
              result.setMessage("Duplicate Method Codes: " + existingCodes);
              result.setData(duplicateList);
              return result;
          }
          if (!existingCodes.isEmpty()) {
        	  Set<String> existingSet = new HashSet<>(existingNames);

        	  List<DisposalMethod> duplicateList = list.stream()
        	          .filter(dm -> existingSet.contains(dm.getMethodName()))
        	          .collect(Collectors.toList());
              result.setCode("1002");
              result.setMessage("Duplicate Method Names: " + existingNames);
              result.setData(duplicateList);
              return result;
          }

          if (!existingNames.isEmpty()) {
        	  Set<String> existingSet = new HashSet<>(existingNames);

        	  List<DisposalMethod> duplicateList = list.stream()
        	          .filter(dm -> existingSet.contains(dm.getMethodName()))
        	          .collect(Collectors.toList());
              result.setCode("1002");
              result.setMessage("Duplicate Method Names: " + existingNames);
              result.setData(duplicateList);
              return result;
          }
	        disposalMethodRepository.saveAll(list);
	        workbook.close();
	        result.setCode("0000");
	        result.setMessage("Success");
	        result.setData(list);
			return result;
	    }

	    private String getCellValue(Cell cell) {
	        if (cell == null) return "";

	        switch (cell.getCellType()) {
	            case STRING:
	                return cell.getStringCellValue().trim();
	            case NUMERIC:
	                return String.valueOf((long) cell.getNumericCellValue());
	            case BOOLEAN:
	                return String.valueOf(cell.getBooleanCellValue());
	            default:
	                return "";
	        }
	    }

	    
}
