package com.inspoworks.ats.api.masters.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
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
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.util.CollectionUtils;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.base.util.DateUtil;
import com.inspoworks.ats.api.dto.ContractDetail;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.dto.AssetDTO;
import com.inspoworks.ats.api.masters.model.Contract;
import com.inspoworks.ats.api.masters.model.ContractAssetMapping;
import com.inspoworks.ats.api.masters.repository.ContractAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.ContractRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.repository.FileRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class ContractService implements BaseService<Contract, String> {
	private Logger logger = LogManager.getLogger(ContractService.class);

	@Autowired
	private ContractRepository contractRepository;

	@Autowired
	private ContractAssetMappingRepository contractAssetRepository;

	@Autowired
	private AssetRepository assetRepository;
	

	@Autowired
	private UserRepository repository; 

	@Autowired
	private FileRepository fileRepository;
	
	
	@Override
	public List<Contract> findAll() {
		try {
			User u = repository.findByEmail(SecurityUtil.getUserName());
			if (u != null) {
				List<Contract> contract = contractRepository.findAll();
				if (!contract.isEmpty()) {
					return contract.stream()
							.sorted(Comparator.comparing(Contract::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return Collections.emptyList();
	}

	public ContractDetail getContractDetail(String contractId) {
		ContractDetail contractDetail = new ContractDetail();
		try {
			Optional<Contract> option = contractRepository.findById(contractId);
			if (option.isPresent()) {
				Contract contract = option.get();
				contractDetail.setContract(contract);
				List<com.inspoworks.ats.api.model.File> files = 	fileRepository.findByMappingId(contractId);
				contractDetail.setAttachments(files);
				
				

				List<ContractAssetMapping> assets = contractAssetRepository.findByContractId(contractId);
				List<AssetDTO> assetDTOs = new ArrayList<>();
				for (ContractAssetMapping contractAssetMapping : assets) {
					Optional<Asset> op = assetRepository.findById(contractAssetMapping.getAssetId());
					if (op.isPresent()) {
						
						Asset a = op.get();
						AssetDTO assetDTO = new AssetDTO();
						assetDTO.setAssetId(a.getAssetId());
						assetDTO.setDescription(a.getDescription());
						assetDTO.setAssetTag(a.getAssetId());;
						assetDTO.setPurchasedCost(a.getCost());
						assetDTO.setPurchasedFrom(a.getVendor());  
						assetDTOs.add(assetDTO);
					}
				}
				
				contractDetail.setAssets(assetDTOs);
				
			}

		} catch (Exception e) {
			logger.error("", e);
		}

		return contractDetail;
	}

	@Override
	public Contract findById(String id) {
		try {
			Optional<Contract> optional = contractRepository.findById(id);
			if (optional.isPresent()) {
				return optional.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Result<Contract> create(Contract t) {
		Result<Contract> result = new Result<>();
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			// if (user != null) {
			if (user == null) {
            result.setCode("1111");
            result.setMessage("User not found");
            return result;
        }

        if (t.getName() == null || t.getName().trim().isEmpty()) {
            result.setCode("1111");
            result.setMessage("Contract name is required");
            return result;
        }
        if (t.getType() == null || t.getType().trim().isEmpty()) {
            result.setCode("1111");
            result.setMessage("Contract type is required");
            return result;
        }
        if (t.getVendor() == null || t.getVendor().trim().isEmpty()) {
            result.setCode("1111");
            result.setMessage("Vendor is required");
            return result;
        }

       List<Contract> duplicates = contractRepository.findDuplicateContracts1(
                t.getName().trim(), t.getType().trim(), t.getVendor().trim());

        if (!duplicates.isEmpty()) {
            result.setCode("1111");
            result.setMessage("Contract already exists for Name '" + t.getName()
                    + "', Type '" + t.getType() + "', Vendor '" + t.getVendor() + "'");
            return result;
        }
				t.setStatus("ACTIVE");
				t.setId(CommonUtil.getID("CON",contractRepository.count()));
				CommonUtil.setCreatedOn(t);
				contractRepository.save(t);
				result.setCode("0000");
				result.setMessage("Successfully Created");
				result.setData(t);
			// }
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<Contract> update(Contract t) {
		Result<Contract> result = new Result<>();
		try {
			Optional<Contract> optional = contractRepository.findById(t.getId());
			if (optional.isPresent()) {
				Contract contract = optional.get();
				contract.setName(t.getName());
				contract.setType(t.getType());
				contract.setRenewed(t.isRenewed());
				contract.setDescription(t.getDescription());
				contract.setFromDate(t.getFromDate());
				//  if (t.getToDate() != null && !t.getToDate().equals(contract.getToDate())) {
                // contract.setExpiryNotified(false);
                // }
				  boolean toDateChanged = t.getToDate() != null &&
                    (contract.getToDate() == null
                            || t.getToDate().getTime() != contract.getToDate().getTime());

					// Also re-notify if reminder window changed (e.g. 17 vs old value)
					boolean reminderChanged = t.getRenewalReminderDays() != null
							&& !t.getRenewalReminderDays().equals(contract.getRenewalReminderDays());

					if (toDateChanged || reminderChanged) {
						contract.setExpiryNotified(false);
						logger.info("Contract {} expiryNotified reset to false (toDateChanged={}, reminderChanged={})",
								contract.getId(), toDateChanged, reminderChanged);
					}
				contract.setToDate(t.getToDate());
				// contract.setAssets(t.getAssets());
				contract.setStatus(t.getStatus());
				contract.setVendor(t.getVendor());
				contract.setVersionNo(t.getVersionNo());
				contract.setCost(t.getCost());
				contract.setRenewalReminderDays(t.getRenewalReminderDays());
				CommonUtil.setModifiedOn(contract);
				contractRepository.save(contract);
				result.setCode("0000");
				result.setMessage("Successfully Updated");
				result.setData(contract);
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

@Override
public Result<Contract> delete(String id) {
    Result<Contract> result = new Result<>();
    try {
        Optional<Contract> valid = contractRepository.findById(id);
        if (valid.isPresent()) {
            Contract contract = valid.get();
            if ("INACTIVE".equals(contract.getStatus())) {
                contract.setStatus("ACTIVE");
                result.setMessage("Contract Activated Successfully");
            } else {
                contract.setStatus("INACTIVE");
                result.setMessage("Contract Deactivated Successfully");
            }
            contractRepository.save(contract);
            result.setCode("0000");
        } else {
            result.setCode("1111");
            result.setMessage("Contract Not Found");
        }
    } catch (Exception e) {
        result.setCode("1111");
        logger.error("", e);
    }
    return result;
}
	public Contract findByAssetId(String assetId) {
		try {
			Contract contract = contractRepository.findById(assetId).get();
//			mongoOperations.findOne(new Query(Criteria.where("assets").in(assetId)), Contract.class);
			if(contract != null) {
				return contract;
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	public Result<Contract> mapToAsset(String assetId, String contractId) {
		Result<Contract> result = new Result<Contract>();
		ContractAssetMapping assetMap= contractAssetRepository.findByContractIdAndAssetId(contractId , assetId);
		
		if(assetMap!=null) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.ALREADYEXIST);
			result.setData(null);
			return result;
		}
		
		assetMap = new ContractAssetMapping();
		assetMap.setId(ConfigUtil.generatePrimaryKey());
		assetMap.setAssetId(assetId);
		assetMap.setContractId(contractId);		
		contractAssetRepository.save(assetMap);
		result.setCode(StringIteration.SUCCESS_CODE);
		result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
		result.setData(contractRepository.findById(contractId).orElse(null));		
		return result;
	}
	
	public Result<Contract> unmapFromAsset(String assetId, String contractId) {
    Result<Contract> result = new Result<Contract>();
    ContractAssetMapping assetMap = contractAssetRepository.findByContractIdAndAssetId(contractId, assetId);

    if (assetMap == null) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(StringIteration.NOTFOUND); 
        result.setData(null);
        return result;
    }

    contractAssetRepository.delete(assetMap);

    result.setCode(StringIteration.SUCCESS_CODE);
    result.setMessage(StringIteration.DELETEDSUCCESSFULLY); 
    result.setData(contractRepository.findById(contractId).orElse(null));
    return result;
}
	public void updateKey(Map<String, BiConsumer<Contract, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("name", (contract, cell) -> contract.setName(cell.getStringCellValue()));
		columnPropertyMapping.put("description", (contract, cell) -> contract.setDescription(cell.getStringCellValue())); 
		columnPropertyMapping.put("cost", (contract, cell) -> contract.setCost(String.valueOf(cell.getNumericCellValue())));
		columnPropertyMapping.put("vendor", (contract, cell) -> contract.setVendor(String.valueOf(cell.getStringCellValue())));
		columnPropertyMapping.put("type", (contract, cell) -> contract.setType(cell.getStringCellValue()));
		columnPropertyMapping.put("fromDate", (contract, cell) -> contract.setFromDate(cell.getDateCellValue()));
		columnPropertyMapping.put("toDate", (contract, cell) -> contract.setToDate(cell.getDateCellValue())); 
		columnPropertyMapping.put("renewed", (contract, cell) -> contract.setRenewed(cell.getBooleanCellValue())); 
		columnPropertyMapping.put("assets", (contract, cell) -> {
			List<String> list = new ArrayList<String>();
			String data = cell.getStringCellValue();
				
			if(data.contains(",")){
				for(String s : data.split(",")) {
					list.add(s);
				}
				contract.setAssets(list);
			}
			else {
				contract.setAssets(Arrays.asList(data));	
			} 
		}); 

	}
	

	public List<Contract> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
		User user = repository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<Contract> contracts = new ArrayList<Contract>(); 
			XSSFSheet  sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<Contract, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    Contract contract = new Contract();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(contract, cell);
				        contract.setCreatedOn(new Date());
				      }
			    }
 			   contracts.add(contract); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!CollectionUtils.isNullOrEmpty(contracts)) {
				contracts.forEach(contr->{
 					
					contr.setStatus("ACTIVE");
					contractRepository.save(contr);
				});	
			} 
			return contracts;
			}
		return new ArrayList<Contract>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	public Page<Contract> contractPagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return contractRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return contractRepository.findAllPages(pageable);
	    }
	}

	public Result<List<Asset>> getAssetsByContractId(String contractId) {
    Result<List<Asset>> result = new Result<>();
    try {
        List<ContractAssetMapping> mappings = contractAssetRepository.findAllByContractId(contractId);

        if (mappings.isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("No assets mapped to this contract.");
            result.setData(null);
            return result;
        }

        List<String> assetIds = mappings.stream()
                .map(ContractAssetMapping::getAssetId)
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
