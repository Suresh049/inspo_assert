package com.inspoworks.ats.api.masters.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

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
import com.inspoworks.ats.api.masters.model.AssetClassification;
import com.inspoworks.ats.api.masters.model.AssetType;
import com.inspoworks.ats.api.masters.repository.AssetClassificationRepository;
import com.inspoworks.ats.api.masters.repository.AssetTypeRepository;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.model.Asset;
@Component
public class AssetClassificationService implements BaseService<AssetClassification, String> {
	private Logger logger = LogManager.getLogger(AssetClassificationService.class);

	@Autowired
	private AssetClassificationRepository classificationRepository;

	@Autowired
	private UserRepository repository;
    @Autowired
    private AssetTypeRepository assetTypeRepository;
	@Autowired
	private AssetRepository assetRepository;

	@Override
	public List<AssetClassification> findAll() {
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
				List<AssetClassification> asset = classificationRepository.findByStatusIgnoreCase("active");
				if (!asset.isEmpty()) {
					return asset;
				}
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public AssetClassification findById(String id) {
		try {
			Optional<AssetClassification> optional = classificationRepository.findById(id);
			if (optional.isPresent()) {
				return optional.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Result<AssetClassification> create(AssetClassification t) {
		Result<AssetClassification> result = new Result<>();
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				// List<AssetClassification> list = classificationRepository.findByDescriptionAndOrgId(t.getDescription() , user.getOrgId());
				String trimmedDescription = t.getDescription().trim();
                // List<AssetClassification> list = classificationRepository
                // .findByDescriptionIgnoreCase(trimmedDescription);
		           List<AssetClassification> list = classificationRepository
							.findByDescriptionIgnoreCaseAndStatusIgnoreCase(trimmedDescription, "Active");

					if (!list.isEmpty()) {
						result.setCode("1111");
						result.setMessage("Already exist");
						return result;
					}
				
					if (t.getAssetType() != null && t.getAssetType().getId() != null) {
                        Optional<AssetType> assetTypeOpt = assetTypeRepository.findById(t.getAssetType().getId());
                        if (assetTypeOpt.isPresent()) {
                            t.setAssetType(assetTypeOpt.get());
                        } else {
                            result.setCode("1111");
                            result.setMessage("Invalid AssetType ID");
                            return result;
                        }
                    }
					 long count = classificationRepository.count() + 1;
                String newId = CommonUtil.getID("ACN", count);
                while (classificationRepository.findById(newId).isPresent()) {
                    count++;
                    newId = CommonUtil.getID("ACN", count);
                }
					t.setDescription(trimmedDescription);
					t.setCategoryId(newId);
					t.setStatus("Active");
					CommonUtil.setCreatedOn(t);
					classificationRepository.save(t);
					result.setCode("0000");
					result.setMessage("Successfully Created");
					result.setData(t);
				} 
				// else {
				// 	result.setCode("1111");
				// 	result.setMessage("Already exist");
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
	public Result<AssetClassification> update(AssetClassification t) {
		Result<AssetClassification> result = new Result<>();
		try {
			Optional<AssetClassification> optional = classificationRepository.findById(t.getCategoryId());
			if (optional.isPresent()) {
				// List<AssetClassification> list = classificationRepository.findByDescription(t.getDescription());
  List<AssetClassification> list = classificationRepository
                .findByDescriptionIgnoreCase(t.getDescription().trim());
            boolean isDuplicate = list.stream()
                .anyMatch(a -> !a.getCategoryId().equals(t.getCategoryId()));
				if (!isDuplicate) {
					optional.get().setDescription(t.getDescription());
					 if (t.getAssetType() != null && t.getAssetType().getId() != null) {
                        Optional<AssetType> assetTypeOpt = assetTypeRepository.findById(t.getAssetType().getId());
                        assetTypeOpt.ifPresent(optional.get()::setAssetType);
                    }
					 CommonUtil.setModifiedOn(optional.get());
					classificationRepository.save(optional.get());
					result.setCode("0000");
					result.setMessage("Successfully Updated");
					// result.setData(t);
					 result.setData(optional.get());
				} else {
					result.setCode("1111");
					result.setMessage("Already exist");
				}
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<AssetClassification> delete(String id) {
		Result<AssetClassification> result = new Result<>();
		try {
			Optional<AssetClassification> existing = classificationRepository.findById(id);
			if (!existing.isPresent()) {
            result.setCode("1111");
            result.setMessage("Asset classification not found");
            return result;
        }

			 List<Asset> linkedAssets = assetRepository.findByCategory(id);
        if (!linkedAssets.isEmpty()) {
            result.setCode("1111");
            result.setMessage("Cannot delete. " + linkedAssets.size() + " asset(s) are linked to this classification.");
            return result;
        }
			// classificationRepository.deleteById(id);
			AssetClassification classification = existing.get();
			classification.setStatus("DELETE");
			classificationRepository.save(classification);
			result.setCode("0000");
			result.setMessage("Successfully deleted");
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	
	public void updateKey(Map<String, BiConsumer<AssetClassification, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("classification", (AssetClassification, cell) -> AssetClassification.setDescription(cell.getStringCellValue()));
 	}
	

	public List<AssetClassification> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
			User user  = repository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<AssetClassification> assetClassi = new ArrayList<AssetClassification>(); 
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<AssetClassification, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    AssetClassification AssetClassification = new AssetClassification();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(AssetClassification, cell);
				        AssetClassification.setCreatedOn(new Date());
				      }
			    }
 			   assetClassi.add(AssetClassification); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!CollectionUtils.isNullOrEmpty(assetClassi)) {
				assetClassi.forEach(AssetClassification->{
					AssetClassification.setCategoryId("AC000" + classificationRepository.count()+1);
					
					classificationRepository.save(AssetClassification);
				});	
			} 
			 return assetClassi;
		}
		return new ArrayList<AssetClassification>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	public List<AssetClassification> findByDepartMentIdAndSiteId(String categoryId) {
		List<AssetClassification> assetClassifications=new ArrayList<AssetClassification>();
		if(null!=categoryId) {
			assetClassifications=classificationRepository.findByDepartMentIdAndSiteId(categoryId);
			
		}else {
			assetClassifications=classificationRepository.findAll();
		}
		
		return assetClassifications;
	}


// public Result<List<AssetClassification>> getCategoriesByAssetId(String assetId) {
//     Result<List<AssetClassification>> result = new Result<>();
//     try {
//         Asset asset = assetRepository.findById(assetId).orElse(null);

//         if (asset == null) {
//             result.setCode("1111");
//             result.setMessage("Asset not found for ID: " + assetId);
//             return result;
//         }

//         String assetTypeId = asset.getAssetTypeId();

//         if (assetTypeId == null || assetTypeId.isEmpty()) {
//             result.setCode("1111");
//             result.setMessage("No assetTypeId linked to asset: " + assetId);
//             return result;
//         }

//         List<AssetClassification> categories = 
//             classificationRepository.findByAssetType_Id(assetTypeId);

//         result.setCode("0000");
//         result.setMessage("Categories fetched successfully");
//         result.setData(categories);

//     } catch (Exception e) {
//         result.setCode("1111");
//         result.setMessage("Error fetching categories");
//         logger.error("Error in getCategoriesByAssetId", e);
//     }
//     return result;
// }

public Result<List<AssetClassification>> getCategoriesByAssetId(String assetTypeId) {
    Result<List<AssetClassification>> result = new Result<>();
    try {

        if (assetTypeId == null || assetTypeId.isEmpty()) {
            result.setCode("1111");
            result.setMessage("assetTypeId is required");
            return result;
        }

        List<AssetClassification> categories =
            // classificationRepository.findByAssetType_Id(assetTypeId);
			 classificationRepository.findByAssetType_IdAndStatusIgnoreCase(assetTypeId, "active");

        if (categories == null || categories.isEmpty()) {
            result.setCode("1111");
            result.setMessage("No classifications found for assetTypeId: " + assetTypeId);
            return result;
        }

        result.setCode("0000");
        result.setMessage("Categories fetched successfully");
        result.setData(categories);

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage("Error fetching categories");
        logger.error("Error in getCategoriesByAssetId", e);
    }
    return result;
}


public Page<AssetClassification> classificationsPagination(PageRequestData t) {
	Pageable pageable = PageRequest.of(
            t.getPage(),
            t.getSize()
    );

    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
        return classificationRepository.findBySearchData(t.getSearch(), pageable);
    } else {
        return classificationRepository.findAllPages(pageable);
    }
}
}
