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
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.dto.AssetTypeCountDTO;
import com.inspoworks.ats.api.masters.dto.AssetTypeCountResponse;
import com.inspoworks.ats.api.masters.model.AssetType;
import com.inspoworks.ats.api.masters.repository.AssetClassificationRepository;
import com.inspoworks.ats.api.masters.repository.AssetTypeRepository;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import org.springframework.data.domain.Sort;

@Component
public class AssetTypeService implements BaseService<AssetType, String> {
	private Logger logger = LogManager.getLogger(AssetTypeService.class);

	@Autowired
	private AssetTypeRepository assetTypeRepository;

	@Autowired
	private UserRepository repository;

	@Autowired
    private AssetRepository assetRepository;

	@Autowired
	private AssetClassificationRepository assetClassificationRepository;
    
	@Override
    public List<AssetType> findAll() {
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            List<AssetType> asset = assetTypeRepository.findByStatusIgnoreCase("active");
            if (!asset.isEmpty()) {
                return asset.stream()
                        .sorted(Comparator.comparing(
                                AssetType::getCreatedOn,
                                Comparator.nullsLast(Comparator.reverseOrder())
                        ))
                        .collect(Collectors.toList());
            }
        }
    } catch (Exception e) {
        logger.error("", e);
    }
    return null;
}

	@Override
	public AssetType findById(String id) {
		try {
			Optional<AssetType> assetType = assetTypeRepository.findById(id);
			if (assetType.isPresent()) {
				return assetType.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Result<AssetType> create(AssetType t) {
		Result<AssetType> result = new Result<>();
		try {
			 User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            // List<AssetType> list = assetTypeRepository.findByAssetTypeIgnoreCase(t.getAssetType().trim());

            // if (list.isEmpty()) {
            List<AssetType> activeList = assetTypeRepository
                    .findByAssetTypeIgnoreCaseAndStatusIgnoreCase(t.getAssetType().trim(), "Active");

            if (!activeList.isEmpty()) {
                result.setCode("1111");
                result.setMessage("Already Exist");
                return result;
            }
                t.setAssetType(t.getAssetType().trim());
				t.setStatus("Active");
                CommonUtil.setCreatedOn(t);
                t.setId(CommonUtil.getID("ATY", assetTypeRepository.count() + 1));
                assetTypeRepository.save(t);
                result.setCode("0000");
                result.setMessage("Successfully Created");
                result.setData(t);
            // } else {
            //     result.setCode("1111");
            //     result.setMessage("Already Exist");
            // }

        } else {
            result.setCode("1111");
            result.setMessage("Unauthorized User");
        }
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage(e.getMessage());
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<AssetType> update(AssetType t) {
		Result<AssetType> result = new Result<>();
		try {
			Optional<AssetType> assetType = assetTypeRepository.findById(t.getId());
			if (assetType.isPresent()) {
				List<AssetType> list = assetTypeRepository.findByAssetType(t.getAssetType());
//				mongoOperations.find(
//				new Query(Criteria.where("assetType").regex(t.getAssetType().trim(), "i")), AssetType.class);
				
                boolean isDuplicate = list.stream()
                .anyMatch(existing -> !existing.getId().equals(t.getId()));
                if (!isDuplicate) {
					assetType.get().setAssetType(t.getAssetType());
					CommonUtil.setModifiedOn(t);
					assetTypeRepository.save(assetType.get());
					result.setCode("0000");
					result.setMessage("Updated successfully");
					result.setData(assetType.get());
				}
			} else {
				result.setCode("1111");
				result.setMessage("Aleary Exist");
			}

		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<AssetType> delete(String id) {
		Result<AssetType> result = new Result<>();
		try {
			AssetType assetType = assetTypeRepository.findByIdAndStatus(id, "Active")
                .orElse(null);
			boolean isInUse = assetRepository.existsByAssetTypeId(id);

        if (isInUse) {
            result.setCode("1111");
            result.setMessage("Cannot delete. Asset type is already in use by one or more assets.");
            return result;
        }
		 boolean isReferencedInClassification = assetClassificationRepository.existsByAssetTypeId(id);
        if (isReferencedInClassification) {
            result.setCode("1111");
            result.setMessage("Cannot delete. Asset type is referenced in one or more asset classifications.");
            return result;
        }
			// assetTypeRepository.deleteById(id);
			assetType.setStatus("DELETE");
        assetTypeRepository.save(assetType);

			result.setCode("0000");
			result.setMessage("Successfully deleted");
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}
	
	public void updateKey(Map<String, BiConsumer<AssetType, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("assetType", (AssetType, cell) -> AssetType.setAssetType(cell.getStringCellValue()));
  	}
	

	public List<AssetType> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
		User user = repository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<AssetType> departments = new ArrayList<AssetType>(); 
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<AssetType, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    AssetType AssetType = new AssetType();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(AssetType, cell);
				        AssetType.setCreatedOn(new Date());
				      }
			    }
 			   departments.add(AssetType); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!CollectionUtils.isNullOrEmpty(departments)) {
				departments.forEach(AssetType->{
					AssetType.setId("AST000" + assetTypeRepository.count()+1);
					
 					assetTypeRepository.save(AssetType);
				});	
			} 
			 return departments;
		}
		return new ArrayList<AssetType>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	public Page<AssetType> assetTypePagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );
    //  Sort sort = Sort.by(Sort.Order.desc("createdOn").nullsLast());
    //  Pageable pageable = PageRequest.of(t.getPage(), t.getSize(), sort);
	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return assetTypeRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return assetTypeRepository.findAllPages(pageable);
	    }
	}

	public AssetTypeCountResponse assetTypePaginationWithCount(PageRequestData t) {
    List<AssetTypeCountDTO> list;

    if (t != null && t.getSearch() != null && !t.getSearch().isEmpty()) {
        list = assetTypeRepository.findWithAssetCountBySearch(t.getSearch());
    } else {
        list = assetTypeRepository.findAllWithAssetCount();
    }

    return new AssetTypeCountResponse(list);
}

}
