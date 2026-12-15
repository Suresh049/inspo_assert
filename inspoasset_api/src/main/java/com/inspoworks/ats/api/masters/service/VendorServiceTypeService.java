package com.inspoworks.ats.api.masters.service;

import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.VendorServiceType;
import com.inspoworks.ats.api.masters.model.VendorServiceTypeMapping;
import com.inspoworks.ats.api.masters.repository.VendorServiceRepository;
import com.inspoworks.ats.api.masters.repository.VendorServiceTypeMappingRepository;
import com.inspoworks.ats.api.masters.repository.VendorServiceTypeRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList; 
import java.util.Date;
import java.util.HashMap; 
import java.util.Map; 
import java.util.function.BiConsumer; 
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import com.amazonaws.util.CollectionUtils;
@Component
public class VendorServiceTypeService implements BaseService<VendorServiceType, String>{
	private Logger logger = LogManager.getLogger(VendorServiceTypeService.class);
	
	
    @Autowired
    private VendorServiceTypeRepository repository;
    
    @Autowired
    private UserRepository userRepository;
	
	@Autowired
    private VendorServiceRepository vendorServiceRepository;

	@Autowired
	private VendorServiceTypeMappingRepository serviceTypeMappingRepository;

	@Autowired
	private VendorServiceTypeRepository serviceTypeRepository;
	@Override
	public List<VendorServiceType> findAll() {
        try {
        	User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
				List<VendorServiceType> list = repository.findByStatusIgnoreCase("active");
//				mongoOperations.find(new Query(Criteria.where("orgId").is(user.getOrgId())), VendorServiceType.class);
				if(!list.isEmpty()) {
					return list;
				}
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public VendorServiceType findById(String id) {
		try {
			Optional<VendorServiceType> type = repository.findById(id);
			if(type.isPresent()) {
				return type.get();
			}
			
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

    @Override
	public Result<VendorServiceType> create(VendorServiceType t) {
		Result<VendorServiceType> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
 				String trimmedServiceType = t.getServiceType().trim();
                // List<VendorServiceType> list = repository
                // .findByServiceTypeIgnoreCase(trimmedServiceType);

            // if (list.isEmpty()) {

				List<VendorServiceType> list = repository
						.findByServiceTypeIgnoreCaseAndStatusNot(trimmedServiceType, "DELETE");

				if (!list.isEmpty()) {
					result.setCode("1111");
					result.setMessage("Service type already exists");
					return result;
				}
                t.setServiceType(trimmedServiceType); 
				List<String> lastId = repository.findTopServiceTypeId(PageRequest.of(0, 1));
				String newId = CommonUtil.getNextID("VST", lastId.isEmpty() ? null : lastId.get(0));
				t.setServiceTypeId(newId);
				t.setStatus("Active");
				CommonUtil.setCreatedOn(t);
                repository.save(t);
                result.setCode("0000");
                result.setMessage(StringIteration.SUCCESSFULLYCREATED);
                result.setData(t);
            } 
			// else {
            //     result.setCode("1111");
            //     result.setMessage("Service type already exists");
            // }
			// }
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage(e.getMessage());
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<VendorServiceType> update(VendorServiceType t) {
		Result<VendorServiceType> result = new Result<>();
		try {
			Optional<VendorServiceType> type = repository.findById(t.getServiceTypeId());
			if(type.isPresent()) {
				type.get().setServiceType(t.getServiceType());
				type.get().setDescription(t.getDescription());
				CommonUtil.setModifiedOn(type.get());
				repository.save(type.get());
				result.setCode("0000");
				result.setData(t);
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
			}
			
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	// @Override
	// public Result<VendorServiceType> delete(String id) {
	// 	Result<VendorServiceType> result = new Result<>();
	// 	try {
	// 		Optional<VendorServiceType> type = repository.findById(id);
	// 		if(type.isPresent()) {
	// 			repository.delete(type.get());
	// 			result.setCode("0000");
	// 			result.setData(type.get());
	// 			result.setMessage(StringIteration.SUCCESSFULLYDELETED);
	// 		}
			
	// 	} catch (Exception e) {
	// 		logger.error("", e);
	// 	}
	// 	return result;
	// }
	
@Override
public Result<VendorServiceType> delete(String id) {
    Result<VendorServiceType> result = new Result<>();
    try {
        
        Optional<VendorServiceType> type = repository.findById(id);
        
        if (!type.isPresent()) {
            result.setCode("1111");
            result.setMessage("Service Type not found");
            return result;
        }

        VendorServiceType serviceType = type.get();

        boolean isUsed = vendorServiceRepository.existsByServiceName(id) 
                      || vendorServiceRepository.existsByServiceName(serviceType.getServiceType());

        if (isUsed) {
           
            result.setCode("1111");
            result.setMessage("Cannot delete. This Service Type is already used in Vendor Services.");
            return result;
        }

       
        // repository.delete(serviceType);
		 CommonUtil.setModifiedOn(serviceType); 
        serviceType.setStatus("DELETE");        
        repository.save(serviceType);

        result.setCode("0000");
        result.setData(serviceType);
        result.setMessage(StringIteration.SUCCESSFULLYDELETED);

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage("Delete failed");
        logger.error("", e);
    }
    return result;
}

	public void updateKey(Map<String, BiConsumer<VendorServiceType, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("typeName", (VendorServiceType, cell) -> VendorServiceType.setServiceType(cell.getStringCellValue()));
 		columnPropertyMapping.put("description", (VendorServiceType, cell) -> VendorServiceType.setDescription(cell.getStringCellValue()));  
	}
	

	public List<VendorServiceType> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
		User user = userRepository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<VendorServiceType> departments = new ArrayList<VendorServiceType>(); 
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<VendorServiceType, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    VendorServiceType VendorServiceType = new VendorServiceType();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(VendorServiceType, cell);
				        VendorServiceType.setCreatedOn(new Date());
				      }
			    }
 			   departments.add(VendorServiceType); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!CollectionUtils.isNullOrEmpty(departments)) {
				departments.forEach(VendorServiceType->{
					VendorServiceType.setServiceTypeId("VS000" + repository.count()+1);
					
 					repository.save(VendorServiceType);
				});	
			} 
			 return departments;
		}
		return new ArrayList<VendorServiceType>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	public Page<VendorServiceType> serviceTypePagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return repository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return repository.findAllPages(pageable);
	    }
	}
public Result<VendorServiceType> mapToAsset(String assetId, String serviceTypeId) {
    Result<VendorServiceType> result = new Result<>();
    
    // Check already exists
    VendorServiceTypeMapping mapping = serviceTypeMappingRepository
        .findByServiceTypeIdAndAssetId(serviceTypeId, assetId);

    if (mapping != null) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(StringIteration.ALREADYEXIST);
        result.setData(null);
        return result;
    }

    // Create new mapping
    mapping = new VendorServiceTypeMapping();
    mapping.setId(ConfigUtil.generatePrimaryKey());
    mapping.setAssetId(assetId);
    mapping.setServiceTypeId(serviceTypeId);
    serviceTypeMappingRepository.save(mapping);

    result.setCode(StringIteration.SUCCESS_CODE);
    result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
    result.setData(serviceTypeRepository.findById(serviceTypeId).orElse(null));
    return result;
}

public Result<VendorServiceType> unmapFromAsset(String assetId, String serviceTypeId) {
    Result<VendorServiceType> result = new Result<>();

    VendorServiceTypeMapping mapping = serviceTypeMappingRepository
        .findByServiceTypeIdAndAssetId(serviceTypeId, assetId);

    if (mapping == null) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(StringIteration.NOTFOUND);
        result.setData(null);
        return result;
    }

    serviceTypeMappingRepository.delete(mapping);
    result.setCode(StringIteration.SUCCESS_CODE);
    result.setMessage(StringIteration.DELETEDSUCCESSFULLY);
    result.setData(serviceTypeRepository.findById(serviceTypeId).orElse(null));
    return result;
}



}
