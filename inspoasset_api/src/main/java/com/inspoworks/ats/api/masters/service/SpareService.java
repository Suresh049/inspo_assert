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
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.util.CollectionUtils;
import com.inspoworks.ats.api.almaha.SapB1Service;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.exception.DuplicateSpareException;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.SpareData;
import com.inspoworks.ats.api.masters.model.Site;
import com.inspoworks.ats.api.masters.model.Spare;
import com.inspoworks.ats.api.masters.model.SpareAssetMapping;
import com.inspoworks.ats.api.masters.model.Vendor;
import com.inspoworks.ats.api.masters.repository.SiteRepository;
import com.inspoworks.ats.api.masters.repository.SpareAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.SpareRepository;
import com.inspoworks.ats.api.masters.repository.VendorRepository;
import com.inspoworks.ats.api.quantity.model.SpareItem;
import com.inspoworks.ats.api.quantity.model.SpareItemResponse;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.masters.repository.VendorRepository;
import com.inspoworks.ats.api.service.UnmapReason;
import org.springframework.http.HttpStatus;

@Component
public class SpareService implements BaseService<Spare, String> {

	@Autowired(required = true)
	private SpareRepository spareRepo;

	@Autowired
	private SpareAssetMappingRepository spareAssetMappingRepository;

	@Autowired
	private UserRepository userRepo;

	@Autowired
	private VendorRepository vendorRepo;

    @Autowired
	private SpareAssetMappingRepository spareAssetMappingRepo;

    
    @Autowired
    private SapB1Service sapB1Service;
    

    @Autowired
	private SiteRepository siteRepo;

	@Override
	public List<Spare> findAll() {

		return spareRepo.findAll();
	}

	public List<Spare> findAllActive() {
		return spareRepo.findByStatus("ACTIVE");
	}

	public List<Spare> getSparesByAssetId(String assetId) {
    List<SpareAssetMapping> mappings = spareAssetMappingRepository.findByAssetId(assetId);

    return mappings.stream().map(mapping -> {
        Spare spare = spareRepo.findById(mapping.getSpareId()).orElse(new Spare());
        spare.setPartQuantity(mapping.getPartQuantity()); 
        return spare;
    }).collect(Collectors.toList());
}
	@Override
	public Spare findById(String id) {

		Optional<Spare> spares = spareRepo.findById(id);
		Spare spare = null;
		if (spares.isPresent()) {
			spare = spares.get();
			return spare;
		}
		return spare;
	}
@Override
public Result<Spare> create(Spare t) {
    Result<Spare> result = new Result<>();
    result.setCode(StringIteration.ERROR_CODE1);
    result.setData(null);

    User user = userRepo.findByEmail(SecurityUtil.getUserName());
    if (user == null) {
        result.setMessage(StringIteration.USERNOTFOUND);
        return result;
    }

  
    if (t.getPartName() == null || t.getPartName().trim().isEmpty()) {
        result.setMessage("Part name is required");
        return result;
    }
    if (t.getPartQuantity() == null || t.getPartQuantity().trim().isEmpty()) {
        result.setMessage("Part quantity is required");
        return result;
    }
    if (t.getPartPrice() == null || t.getPartPrice().trim().isEmpty()) {
        result.setMessage("Part price is required");
        return result;
    }

 
    // if (spareRepo.existsByPartNameIgnoreCase(t.getPartName().trim())) {
    //     result.setMessage("Part name '" + t.getPartName() + "' already exists");
    //     return result;
    // }

// if (t.getSite() != null && !t.getSite().trim().isEmpty()) {
//     if (spareRepo.existsByPartNameIgnoreCaseAndSite(t.getPartName().trim(), t.getSite().trim())) {
//         result.setMessage("Part name '" + t.getPartName() + "' already exists for site '" + t.getSite() + "'");
//         return result;
//     }
// } else {
//     if (spareRepo.existsByPartNameIgnoreCase(t.getPartName().trim())) {
//         result.setMessage("Part name '" + t.getPartName() + "' already exists");
//         return result;
//     }
// }
//    if (t.getSite() != null && !t.getSite().trim().isEmpty()) {
//     List<Spare> existingSpares = spareRepo.findByPartNameIgnoreCaseAndSiteAndStatusNot(
//             t.getPartName().trim(), t.getSite().trim(), "DELETE");
//     if (!existingSpares.isEmpty()) {
//         result.setMessage("Part name '" + t.getPartName() + "' already exists for site '" + t.getSite() + "'");
//         return result;
//     }
// } else {
//     List<Spare> existingSpares = spareRepo.findByPartNameIgnoreCaseAndStatusNot(
//             t.getPartName().trim(), "DELETE");
//     if (!existingSpares.isEmpty()) {
//         result.setMessage("Part name '" + t.getPartName() + "' already exists");
//         return result;
//     }
// }
if (t.getSite() != null && !t.getSite().trim().isEmpty()) {
    List<Spare> existingSpares = spareRepo.findByPartNameIgnoreCaseAndSiteAndStatusNot(
            t.getPartName().trim(), t.getSite().trim(), "DELETE");
    if (!existingSpares.isEmpty()) {
        String siteDisplay = t.getSite().trim(); 
        Site site = siteRepo.findBySiteId(t.getSite().trim()); 
        if (site != null) {
            siteDisplay = site.getSiteName(); 
        }
        result.setMessage("Part name '" + t.getPartName() + "' already exists for site '" + siteDisplay + "'");
        return result;
    }
} else {
    List<Spare> existingSpares = spareRepo.findByPartNameIgnoreCaseAndStatusNot(
            t.getPartName().trim(), "DELETE");
    if (!existingSpares.isEmpty()) {
        result.setMessage("Part name '" + t.getPartName() + "' already exists");
        return result;
    }
}
    try {
        double quantity = Double.parseDouble(t.getPartQuantity().trim());
        if (quantity <= 0) {
            result.setMessage("Part quantity must be greater than zero");
            return result;
        }
    } catch (NumberFormatException e) {
        result.setMessage("Part quantity must be a valid number");
        return result;
    }

   
    try {
        double price = Double.parseDouble(t.getPartPrice().trim());
        if (price <= 0) {
            result.setMessage("Part price must be greater than zero");
            return result;
        }
    } catch (NumberFormatException e) {
        result.setMessage("Part price must be a valid number");
        return result;
    }

   
    CommonUtil.setCreatedOn(t);
    t.setCreatedBy(user.getUserId());
    t.setModifiedBy(user.getUserId());
    t.setStatus("ACTIVE");
    t.setSpareId(CommonUtil.getNextSpareId(spareRepo));
    // t.setSpareId(CommonUtil.getID("SPR", spareRepo.count()));

    Spare spare = spareRepo.save(t);
    result.setData(spare);
    result.setCode(StringIteration.SUCCESS_CODE);
    result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
    return result;
}
	
	@Override
	public Result<Spare> update(Spare t) {
		Result<Spare> result = new Result<Spare>();

		Optional<Spare> spares = spareRepo.findById(t.getSpareId());

		if (spares.isPresent()) {
			Spare spare = spares.get();
			spare.setPartName(t.getPartName());
			spare.setPartNumber(t.getPartNumber());
			spare.setPartPrice(t.getPartPrice());
			spare.setPartQuantity(t.getPartQuantity());
			spare.setSite(t.getSite());
			spare.setVendor(t.getVendor());
			spare.setCategory(t.getCategory());
			spare.setDescription(t.getDescription());
			spare = spareRepo.save(spare);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.UPDATEDSUCCESSFULLY);
			result.setData(spare);
		} else {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.NOTFOUND);
			result.setData(null);
		}

		return result;
	}

	@Override
	public Result<Spare> delete(String id) {
		Result<Spare> result = new Result<Spare>();
		try {
			Optional<Spare> valid = spareRepo.findById(id);
			if (valid.isPresent()) {
                 boolean isMapped = spareAssetMappingRepo.existsBySpareId(id);
                if (isMapped) {
                    result.setCode(StringIteration.ERROR_CODE1);
                    result.setMessage("Cannot delete Spare. It is mapped to Assets.");
                    result.setData(null);
                    return result;
                }
				Spare spare = valid.get();
				spare.setStatus("DELETE");
				spareRepo.save(spare);
				// spareRepo.deleteById(id);
                
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage("Spare Deleted Successfully");
				result.setData(spare);
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(StringIteration.NOTFOUND);
				result.setData(null);
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
		
		}
		return result;
	}

	public void updateKey(Map<String, BiConsumer<Spare, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("number",(asset, cell) -> asset.setPartNumber(getCellValueAsString(cell)));
		columnPropertyMapping.put("name", (asset, cell) -> asset.setPartName(getCellValueAsString(cell)));
		columnPropertyMapping.put("price",(asset, cell) -> asset.setPartPrice(String.valueOf(cell.getNumericCellValue())));
		columnPropertyMapping.put("quantity",(asset, cell) -> asset.setPartQuantity(String.valueOf(cell.getNumericCellValue())));
		columnPropertyMapping.put("site", (asset, cell) -> asset.setSite(cell.getStringCellValue()));
		columnPropertyMapping.put("vendor", (asset, cell) -> asset.setVendor(cell.getStringCellValue()));
		columnPropertyMapping.put("category", (asset, cell) -> asset.setCategory(cell.getStringCellValue()));
	    columnPropertyMapping.put("description", (asset, cell) -> asset.setDescription(cell.getStringCellValue()));
        columnPropertyMapping.put("status", (asset, cell) -> asset.setStatus(cell.getStringCellValue()));
    }
private String getCellValueAsString(Cell cell) {
    if (cell == null) return "";
    switch (cell.getCellType()) {
        case NUMERIC:
          
            double val = cell.getNumericCellValue();
            if (val == Math.floor(val)) {
                return String.valueOf((long) val);  
            }
            return String.valueOf(val);
        case STRING:  return cell.getStringCellValue().trim();
        case BOOLEAN: return String.valueOf(cell.getBooleanCellValue());
        case FORMULA: return cell.getCellFormula();
        default:      return "";
    }
}

public ResponseEntity<SpareImportResponse> fileReader(MultipartFile file, String sheetIndex)
        throws FileNotFoundException, IOException {

    User user = userRepo.findByEmail(SecurityUtil.getUserName());

    if (user != null) {

        FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
        XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
        List<Spare> spares = new ArrayList<>();
        XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
        Map<String, BiConsumer<Spare, Cell>> columnPropertyMapping = new HashMap<>();
        updateKey(columnPropertyMapping);

        int rowIndex = 0;
        for (Row row : sheet) {
            if (rowIndex == 0) { rowIndex++; continue; }

            Spare spare = new Spare();
            for (Cell cell : row) {
                int columnIndex = cell.getColumnIndex();
                String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
                if (columnPropertyMapping.containsKey(columnName.trim())) {
                    columnPropertyMapping.get(columnName.trim()).accept(spare, cell);
                    spare.setCreatedOn(new Date());
                }
            }

           
            if (spare.getPartName() == null || spare.getPartName().isBlank() ||
                spare.getPartNumber() == null || spare.getPartNumber().isBlank()) {
                rowIndex++;
                continue;
            }

            spares.add(spare);
            rowIndex++;
        }
        fileInputStream.close();
        workbook.close();

        if (!CollectionUtils.isNullOrEmpty(spares)) {

            List<String> duplicates = new ArrayList<>();
            List<Spare>  newSpares  = new ArrayList<>();

            for (Spare spare : spares) {
                boolean isDuplicate = spareRepo.existsByPartNameAndPartNumberAndPartPriceAndSite(
                    spare.getPartName(),
                    spare.getPartNumber(),
                    spare.getPartPrice(),
                    spare.getSite()
                );

                if (isDuplicate) {
                    duplicates.add(String.format(
                        "partName='%s', partNumber='%s', partPrice='%s', site='%s'",
                        spare.getPartName(), spare.getPartNumber(),
                        spare.getPartPrice(), spare.getSite()
                    ));
                } else {
                    newSpares.add(spare);
                }
            }

            
            if (newSpares.isEmpty()) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    new SpareImportResponse(
                        "FAILED",
                        "Import failed. All " + spares.size() + " records already exist. No data was saved.",
                        0,
                        spares.size(),
                        duplicates,
                        new ArrayList<>()
                    )
                );
            }

            
            String maxId = spareRepo.findMaxSpareId();
            int nextId = (maxId == null || !maxId.startsWith("SPR")) ? 1
                         : Integer.parseInt(maxId.replace("SPR", "")) + 1;

            for (Spare spare : newSpares) {
                CommonUtil.setCreatedOn(spare);
                spare.setCreatedBy(user.getUserId());
                spare.setModifiedBy(user.getUserId());
                spare.setSpareId(String.format("SPR%03d", nextId));
                spareRepo.save(spare);
                nextId++;
            }

            
            if (!duplicates.isEmpty()) {
                return ResponseEntity.status(HttpStatus.OK).body(
                    new SpareImportResponse(
                        "PARTIAL",
                        newSpares.size() + " record(s) saved successfully. " +
                        duplicates.size() + " duplicate record(s) were skipped.",
                        newSpares.size(),
                        duplicates.size(),
                        duplicates,
                        newSpares
                    )
                );
            }

            return ResponseEntity.status(HttpStatus.OK).body(
                new SpareImportResponse(
                    "SUCCESS",
                    "Import successful. All " + newSpares.size() + " records saved.",
                    newSpares.size(),
                    0,
                    new ArrayList<>(),
                    newSpares
                )
            );
        }
    }

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
        new SpareImportResponse(
            "FAILED", "No valid data found in the uploaded file.",
            0, 0, new ArrayList<>(), new ArrayList<>()
        )
    );
}

    private File convertMultiPartToFile(MultipartFile file) throws IOException {
		File convFile = new File(file.getOriginalFilename());
		FileOutputStream fos = new FileOutputStream(convFile);
		fos.write(file.getBytes());
		fos.close();
		return convFile;
	}


	
public Result<Spare> mapToAsset(String assetId, String spareId, String partQuantity) {
    Result<Spare> result = new Result<Spare>();

  
    SpareAssetMapping assetMap = spareAssetMappingRepository
                                    .findBySpareIdAndAssetId(spareId, assetId);
    if (assetMap != null) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(StringIteration.ALREADYEXIST);
        result.setData(null);
        return result;
    }
 System.out.println("► assetId      : " + assetId);
    System.out.println("► spareId      : " + spareId);
    System.out.println("► partQuantity : " + partQuantity);
    
    Spare spare = spareRepo.findById(spareId).orElse(null);
	System.out.println("► masterQty    : " + spare.getPartQuantity());
    if (spare == null) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Spare not found");
        result.setData(null);
        return result;
    }

   
    // int masterQty = Integer.parseInt(spare.getPartQuantity()); 
    int masterQty = (int) Double.parseDouble(spare.getPartQuantity());
    int mappedQty = Integer.parseInt(partQuantity);           

    if (mappedQty > masterQty) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Insufficient quantity. Available: " + masterQty);
        result.setData(null);
        return result;
    }

    
    assetMap = new SpareAssetMapping();
    assetMap.setId(ConfigUtil.generatePrimaryKey());
    assetMap.setAssetId(assetId);
    assetMap.setSpareId(spareId);
    assetMap.setPartQuantity(partQuantity);
    spareAssetMappingRepository.save(assetMap);

   
    int remainingQty = masterQty - mappedQty;         
	System.out.println("remainingQty : " + remainingQty); 
    spare.setPartQuantity(String.valueOf(remainingQty));  
    spareRepo.save(spare);                               
    System.out.println("Saved qty    : " + spare.getPartQuantity());
    result.setCode(StringIteration.SUCCESS_CODE);
    result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
    result.setData(spare);
    return result;
}
	public Page<Spare> sparePagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(t.getPage(), t.getSize());
    Page<Spare> sparePage = (t.getSearch() != null && !t.getSearch().isEmpty())
        ? spareRepo.findBySearchData(t.getSearch(), pageable)
        : spareRepo.findAllPages(pageable);

    sparePage.getContent().forEach(spare -> {
        Vendor vendor = vendorRepo.findById(spare.getVendor()).orElse(null);
        if (vendor != null) {
            spare.setVendorName(vendor.getName());
        }
    });

    return sparePage;
}


public Result<Spare> unmapFromAsset(String assetId, String spareId, String reason) {
    Result<Spare> result = new Result<Spare>();

    UnmapReason unmapReason;
    try {
        unmapReason = UnmapReason.valueOf(reason.toUpperCase());
    } catch (IllegalArgumentException e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Invalid reason. Allowed values: RETURN_TO_STOCK, DAMAGED");
        result.setData(null);
        return result;
    }

    SpareAssetMapping assetMap = spareAssetMappingRepository
                                    .findBySpareIdAndAssetId(spareId, assetId);
    if (assetMap == null) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(StringIteration.NOTFOUND);
        result.setData(null);
        return result;
    }

    Spare spare = spareRepo.findById(spareId).orElse(null);
    if (spare != null) {
        if (unmapReason == UnmapReason.RETURN_TO_STOCK) {
           
            int currentQty  = Integer.parseInt(spare.getPartQuantity());
            int mappedQty   = Integer.parseInt(assetMap.getPartQuantity());
            int restoredQty = currentQty + mappedQty;

            System.out.println("Reason       : RETURN_TO_STOCK");
            System.out.println("currentQty   : " + currentQty);
            System.out.println("mappedQty    : " + mappedQty);
            System.out.println(" restoredQty  : " + restoredQty);

            spare.setPartQuantity(String.valueOf(restoredQty));
            spareRepo.save(spare);

        } else if (unmapReason == UnmapReason.DAMAGED) {
           
            System.out.println("Reason       : DAMAGED — stock unchanged");
        }
    }

    spareAssetMappingRepository.delete(assetMap);

    result.setCode(StringIteration.SUCCESS_CODE);
    result.setMessage(StringIteration.DELETEDSUCCESSFULLY);
    result.setData(spare);
    return result;
}

public List<SpareData> getAssetWiseSpare(String assetId) {
	// TODO Auto-generated method stub
	return spareRepo.getAssetWiseSpare(assetId);
}

public Result<Spare> getSyncSpare() {
	Result<Spare> result=new Result<Spare>();
	// TODO Auto-generated method stub
	com.inspoworks.ats.api.dto.Result<SpareItemResponse> spareList=sapB1Service.getSpareItems(146);
	if(spareList.getData() != null) {
		if(!spareList.getData().getValue().isEmpty()) {
			for (SpareItem item : spareList.getData().getValue()) {
				Optional<Spare> optional=spareRepo.findBySpareCode(item.getItemCode());
				if(!optional.isPresent()) {
				
				Spare spare=new Spare();
				spare.setPartName(item.getItemName());
				spare.setPartNumber(item.getItemCode());
				spare.setPartPrice(String.valueOf(item.getAvgPrice()));
				spare.setPartQuantity(String.valueOf(item.getOnHand()));
				spare.setSite(item.getWhsCode());
				spare.setSpareId(CommonUtil.getNextSpareId(spareRepo));
				spareRepo.save(spare);
				}else {
					Spare spare=optional.get();
					spare.setPartName(item.getItemName());
					spare.setPartNumber(item.getItemCode());
					spare.setPartQuantity(String.valueOf(item.getOnHand()));
					spare.setSite(item.getWhsCode());
					spare.setPartPrice(String.valueOf(item.getAvgPrice()));
					spareRepo.save(spare);
				}
			}
		}
	}
	result.setCode("0000");
	result.setMessage("SAP Parts Sync completed successfully.");
	return result;
}
}
