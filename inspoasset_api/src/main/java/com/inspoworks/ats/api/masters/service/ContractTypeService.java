package com.inspoworks.ats.api.masters.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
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
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.util.CollectionUtils;
import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.ContractType;
import com.inspoworks.ats.api.masters.repository.AssetClassificationRepository;
import com.inspoworks.ats.api.masters.repository.AssetTypeRepository;
import com.inspoworks.ats.api.masters.repository.ContractRepository;
import com.inspoworks.ats.api.masters.repository.ContractTypeRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class ContractTypeService implements BaseCrudController<ContractType, String> {
	private Logger logger = LogManager.getLogger(ContractTypeService.class);

	@Autowired
	private ContractTypeRepository contractTypeRepository;

	@Autowired
	private UserRepository repository;

	@Autowired
	private ContractRepository contractRepository;

	@Autowired
private AssetTypeRepository assetTypeRepository;

@Autowired
private AssetClassificationRepository categoryRepository;

	@Override
	public Iterable<ContractType> findAll() {
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<ContractType> types = contractTypeRepository.findAll();
//				mongoOperations.find(new Query(Criteria.where(Constants.ORGID).is(user.getOrgId())), ContractType.class);
				if (!types.isEmpty()) {
					return types.stream()
							.sorted(Comparator.comparing(ContractType::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}


public Iterable<ContractType> findAllActive() {
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            List<ContractType> types = contractTypeRepository.findByStatusIgnoreCase("active");
            if (!types.isEmpty()) {
                return types.stream()
                        .sorted(Comparator.comparing(ContractType::getCreatedOn, Comparator.reverseOrder()))
                        .collect(Collectors.toList());
            }
        }
    } catch (Exception e) {
        logger.error("", e);
    }
    return null;
}
	@Override
	public ContractType findById(String id) {
		try {
			Optional<ContractType> optinal = contractTypeRepository.findById(id);
			if (optinal.isPresent()) {
				return optinal.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

@Override
public Result<ContractType> create(ContractType t) {
    Result<ContractType> result = new Result<>();
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {

             if (contractTypeRepository.existsByContractTypeNameIgnoreCaseAndStatusIgnoreCase(
        t.getContractTypeName(), "Active")) {
                result.setCode("1112");
                result.setMessage("Contract type name already exists.");
                result.setData(null);
                return result;
            }

            
            if (contractTypeRepository
                    .existsByContractTypeNameIgnoreCaseAndAssetTypeIdAndCategoryAndStatusIgnoreCase(
                        t.getContractTypeName(),
                        t.getAssetTypeId(),
                        t.getCategory(),
						"Active")) {
                result.setCode("1113");
                result.setMessage("Contract type with same name, asset type and category already exists.");
                result.setData(null);
                return result;
            }

            String lastId = contractTypeRepository.findLatestCTYId();
            logger.info(">>> Last CTY ID from DB: [{}]", lastId);

            long nextCount = 1L;
            if (lastId != null && !lastId.isBlank()) {
                nextCount = extractNumber(lastId) + 1L;
            }
            logger.info(">>> Next count: [{}]", nextCount);

            String newId = CommonUtil.getID("CTY", nextCount);
            while (contractTypeRepository.existsById(newId)) {
                logger.warn(">>> ID [{}] already exists, incrementing...", newId);
                nextCount++;
                newId = CommonUtil.getID("CTY", nextCount);
            }

            t.setContractTypeId(newId);
            t.setStatus("ACTIVE");
            CommonUtil.setCreatedOn(t);
            contractTypeRepository.save(t);
            ContractType saved = contractTypeRepository.findById(newId).orElse(t);

            if (saved.getCategory() != null) {
                categoryRepository.findById(saved.getCategory())
                    .ifPresent(cat -> saved.setCategoryName(cat.getDescription()));
            }

            if (saved.getAssetTypeId() != null) {
                assetTypeRepository.findById(saved.getAssetTypeId())
                    .ifPresent(at -> saved.setAssetType(at));
            }

            result.setCode("0000");
            result.setMessage("successfully created");
            result.setData(saved);
        }
    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage(e.getMessage());
        logger.error("", e);
    }
    return result;
}

private long extractNumber(String id) {
        try {
            return Long.parseLong(id.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            logger.error("Failed to parse number from ID: {}", id);
            return 0L;
        }
    }
	@Override
	public Result<ContractType> update(ContractType t) {
		Result<ContractType> result = new Result<>();
		try {
			Optional<ContractType> optinal = contractTypeRepository.findById(t.getContractTypeId());
			if (optinal.isPresent()) {
				 if (contractTypeRepository.existsByContractTypeNameIgnoreCaseAndContractTypeIdNot(
                    t.getContractTypeName(), t.getContractTypeId())) {
                result.setCode("1112");
                result.setMessage("Contract type name already exists.");
                result.setData(null);
                return result;
            }

            if (contractTypeRepository
                    .existsByContractTypeNameIgnoreCaseAndAssetTypeIdAndCategoryAndContractTypeIdNot(
                        t.getContractTypeName(),
                        t.getAssetTypeId(),
                        t.getCategory(),
                        t.getContractTypeId())) {
                result.setCode("1113");
                result.setMessage("Contract type with same name, asset type and category already exists.");
                result.setData(null);
                return result;
            }
				List<ContractType> list = contractTypeRepository.findByDescription(t.getDescription());
				boolean isDuplicate = list.stream()
                .anyMatch(ct -> !ct.getContractTypeId().equals(t.getContractTypeId()));
				if (!isDuplicate) {
					ContractType contractType = optinal.get();
					contractType.setDescription(t.getDescription());
					contractType.setCategory(t.getCategory());
					contractType.setContractTypeName(t.getContractTypeName());
					contractType.setRenewalRule(t.getRenewalRule());
					contractType.setValidity(t.getValidity());
					contractType.setStatus(t.getStatus());
					contractType.setAssetTypeId(t.getAssetTypeId());
					
					CommonUtil.setModifiedOn(contractType);
					contractTypeRepository.save(contractType);
					ContractType saved = contractTypeRepository.findById(t.getContractTypeId()).orElse(contractType);

			if (saved.getCategory() != null) {
				categoryRepository.findById(saved.getCategory())
					.ifPresent(cat -> saved.setCategoryName(cat.getDescription()));
			}
			if (saved.getAssetTypeId() != null) {
				assetTypeRepository.findById(saved.getAssetTypeId())
					.ifPresent(at -> saved.setAssetType(at));
			}
					result.setCode("0000");
					result.setMessage("successfully Updated");
					result.setData(saved);
				} else {
					result.setCode("1111");
					result.setMessage("Aleary exixt");
				}
			} else {
            result.setCode("1111");
            result.setMessage("Record not found");
        }
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<ContractType> delete(String id) {
		Result<ContractType> result = new Result<>();
		try {
			  Optional<ContractType> contractTypeOpt = contractTypeRepository.findById(id);

        if (!contractTypeOpt.isPresent()) {
            result.setCode("1111");
            result.setMessage("Contract Type not found.");
            return result;
        }

        ContractType contractType = contractTypeOpt.get();

        
        List<String> possibleTypeValues = Arrays.asList(
            id,                                
            contractType.getContractTypeName(), 
            contractType.getDescription()       
        ).stream()
         .filter(v -> v != null && !v.isEmpty())
         .collect(Collectors.toList());

       
        boolean isUsed = contractRepository.existsByTypeIn(possibleTypeValues);

        if (isUsed) {
            result.setCode("1111");
            result.setMessage("Cannot delete '" + contractType.getContractTypeName() 
                + "'. It is already linked to one or more Contracts.");
            return result;
        }
        
			// contractTypeRepository.deleteById(id);
			CommonUtil.setModifiedOn(contractType); 
			contractType.setStatus("DELETE");       
			contractTypeRepository.save(contractType);
			result.setCode("0000");
			result.setMessage("Successfully Deleted");
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public void updateKey(Map<String, BiConsumer<ContractType, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("contractType",
				(ContractType, cell) -> ContractType.setDescription(cell.getStringCellValue()));
	}

	public List<ContractType> fileReader(MultipartFile file, String sheetIndex)
			throws FileNotFoundException, IOException {
		User user = repository.findByEmail(SecurityUtil.getUserName());

		if (user != null) {

			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
			List<ContractType> departments = new ArrayList<ContractType>();
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
			Map<String, BiConsumer<ContractType, Cell>> columnPropertyMapping = new HashMap<>();
			updateKey(columnPropertyMapping);

			int rowIndex = 0;
			for (Row row : sheet) {
				if (rowIndex == 0) {
					rowIndex++;
					continue;
				}
				ContractType ContractType = new ContractType();
				for (Cell cell : row) {
					int columnIndex = cell.getColumnIndex();
					String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
					System.out.println(columnName);
					if (columnPropertyMapping.containsKey(columnName.trim())) {
						columnPropertyMapping.get(columnName.trim()).accept(ContractType, cell);
						ContractType.setCreatedOn(new Date());
					}
				}
				departments.add(ContractType);
				rowIndex++;
			}
			fileInputStream.close();
			workbook.close();

			if (!CollectionUtils.isNullOrEmpty(departments)) {
				departments.forEach(ContractType -> {
					ContractType.setContractTypeId("CT000" + contractTypeRepository.count() + 1);
				
					contractTypeRepository.save(ContractType);
				});
			}
			return departments;
		}
		return new ArrayList<ContractType>();
	}

	private File convertMultiPartToFile(MultipartFile file) throws IOException {
		File convFile = new File(file.getOriginalFilename());
		FileOutputStream fos = new FileOutputStream(convFile);
		fos.write(file.getBytes());
		fos.close();
		return convFile;
	}

	public Page<ContractType> search(String search, Pageable pageable) {
    
    Page<ContractType> page;
    if (search != null && !search.isEmpty() && !"".equalsIgnoreCase(search)) {
        page = contractTypeRepository.search(search, pageable);
    } else {
        page = contractTypeRepository.findAllPages(pageable);
    }

    page.getContent().forEach(contractType -> {
        if (contractType.getCategory() != null) {
            categoryRepository.findById(contractType.getCategory())
                .ifPresent(cat -> contractType.setCategoryName(cat.getDescription()));
        }

      
        if (contractType.getAssetTypeId() != null) {
            assetTypeRepository.findById(contractType.getAssetTypeId())
                .ifPresent(at -> contractType.setAssetType(at));
        }
    });

    return page;
}
}
