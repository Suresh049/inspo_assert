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
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.util.CollectionUtils;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.exception.DuplicateVendorServiceException;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.GeneralLedger;
import com.inspoworks.ats.api.masters.model.VendorService;
import com.inspoworks.ats.api.masters.model.VendorServiceType;
import com.inspoworks.ats.api.masters.model.VendorServiceTypeMapping;
import com.inspoworks.ats.api.masters.repository.GeneralLedgerRepository;
import com.inspoworks.ats.api.masters.repository.VendorServiceRepository;
import com.inspoworks.ats.api.masters.repository.VendorServiceTypeMappingRepository;
import com.inspoworks.ats.api.masters.repository.VendorServiceTypeRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.masters.repository.VendorServiceTypeMappingRepository;
import java.util.Set;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.apache.poi.ss.usermodel.CellType;
import com.inspoworks.ats.api.base.util.DateUtil;
import org.springframework.http.HttpStatus;


@Component
public class VendorServiceService implements BaseService<VendorService, String>{
	private Logger logger = LogManager.getLogger(VendorServiceService.class);
	
	@Autowired
	private VendorServiceRepository repository;
	
	@Autowired
	private UserRepository userRepository;
	
	@Autowired
	private VendorServiceTypeRepository serviceTypeRepository;
	
	@Autowired
	private GeneralLedgerRepository generalLedgerRepository;
   @Autowired
	private VendorServiceTypeMappingRepository serviceTypeMappingRepository;
	

	@Override
	public List<VendorService> findAll() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
				List<VendorService> service = repository.findAll();
//				mongoOperations.find(new Query(Criteria.where("orgId").is(user.getOrgId())), VendorService.class);
				if(!service.isEmpty()) {
					for (VendorService vendorService : service) {
						Optional<VendorServiceType> serviceType = serviceTypeRepository.findById(vendorService.getServiceName());
						if(serviceType.isPresent()) {
							vendorService.setServiceName(serviceType.get().getServiceType());
						}
						Optional<GeneralLedger> generalLedger = generalLedgerRepository.findById(vendorService.getGlAccount());
						if(generalLedger.isPresent()) {
							vendorService.setGlAccount(generalLedger.get().getGlName());
						}
					}
					
					return service;
				}
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
	
public Result<List<VendorService>> getByAssetId(String assetId) {
    Result<List<VendorService>> result = new Result<>();
    try {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            List<VendorService> list = repository.findByAssetId(assetId);

            if (list == null || list.isEmpty()) {
				
                result.setMessage("No services found for assetId: " + assetId);
                return result;
            }
		list.forEach(service -> {
						if (service.getServiceTypeId() != null) {
							serviceTypeRepository
								.findById(service.getServiceTypeId()) 
								.ifPresent(type -> service.setServiceType(type.getServiceType()));
						}
					});
            result.setData(list);
            result.setMessage("Success");
        } else {
        
            result.setMessage("Unauthorized user");
        }
    } catch (Exception e) {
        logger.error("Error fetching vendor services for assetId: " + assetId, e);
        result.setMessage("Error fetching vendor services");
    }
    return result;
}

	@Override
	public VendorService findById(String id) {
		try {
			Optional<VendorService> optional = repository.findById(id);
			if(optional.isPresent()) {
				VendorService vendorService = optional.get();
				Optional<VendorServiceType> serviceType = serviceTypeRepository.findById(vendorService.getServiceName());
				if(serviceType.isPresent()) {
					vendorService.setServiceName(serviceType.get().getServiceType());
				}
				Optional<GeneralLedger> generalLedger = generalLedgerRepository.findById(vendorService.getGlAccount());
				if(generalLedger.isPresent()) {
					vendorService.setGlAccount(generalLedger.get().getGlName());
				}
				
				return vendorService;
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<VendorService> create(VendorService t) {
		Result<VendorService> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
				CommonUtil.setCreatedOn(t);

				
				
if (t.getAssetId() != null && t.getServiceTypeId() != null && t.getVendor() != null) {
    
    logger.info("DEBUG >>> Checking duplicate for assetId={}, serviceTypeId={}, vendor={}", 
        t.getAssetId(), t.getServiceTypeId(), t.getVendor());
    
    VendorService duplicate = repository.findByAssetIdAndServiceTypeIdAndVendor(
        t.getAssetId(), t.getServiceTypeId(), t.getVendor()
    );
    
    logger.info("DEBUG >>> Duplicate found: {}", duplicate);
    
    if (duplicate != null) {
        result.setCode("1112");
        result.setMessage("Duplicate entry: A service with the same Asset, Service Type and Vendor already exists.");
        return result;
    }
}
				 t.setCreatedBy(user.getUserId());
                 t.setModifiedBy(user.getUserId());
				t.setServiceId(CommonUtil.getID("VS", repository.count()));
				repository.save(t);
                syncMappingsForAsset(t.getAssetId());
        if (t.getAssetId() != null && t.getServiceTypeId() != null) {
            VendorServiceTypeMapping existing = serviceTypeMappingRepository
                .findByServiceTypeIdAndAssetId(t.getServiceTypeId(), t.getAssetId());

            if (existing == null) {
                VendorServiceTypeMapping mapping = new VendorServiceTypeMapping();
                mapping.setId(ConfigUtil.generatePrimaryKey());
                mapping.setAssetId(t.getAssetId());
                mapping.setServiceTypeId(t.getServiceTypeId());
                serviceTypeMappingRepository.save(mapping);
            }
            
        }
       
        if (t.getServiceTypeId() != null) {
            serviceTypeRepository.findById(t.getServiceTypeId())
                .ifPresent(vst -> t.setServiceType(vst.getServiceType()));
        }
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(t);
			}
			
		} catch (Exception e) {
			result.setCode("1111");
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<VendorService> update(VendorService t) {
		Result<VendorService> result = new Result<>();
        try {
        	Optional<VendorService> optional = repository.findById(t.getServiceId());
			if(optional.isPresent()) {
				optional.get().setServiceName(t.getServiceName());
				optional.get().setGlAccount(t.getGlAccount());
				optional.get().setDescription(t.getDescription());
				optional.get().setStatus(t.getStatus());
				optional.get().setAssetId(t.getAssetId());
				optional.get().setServiceTypeId(t.getServiceTypeId());
				optional.get().setServiceExpiry(t.getServiceExpiry());
				optional.get().setVendor(t.getVendor());
				optional.get().setCost(t.getCost());


			if (t.getAssetId() != null && t.getServiceTypeId() != null && t.getVendor() != null) {
    
    logger.info("DEBUG >>> Checking duplicate for assetId={}, serviceTypeId={}, vendor={}", 
        t.getAssetId(), t.getServiceTypeId(), t.getVendor());
    
    VendorService duplicate = repository.findByAssetIdAndServiceTypeIdAndVendor(
        t.getAssetId(), t.getServiceTypeId(), t.getVendor()
    );
    
    logger.info("DEBUG >>> Duplicate found: {}", duplicate);
    
    if (duplicate != null) {
        result.setCode("1112");
        result.setMessage("Duplicate entry: A service with the same Asset, Service Type and Vendor already exists.");
        return result;
    }
}
				CommonUtil.setModifiedOn(optional.get());
				repository.save(optional.get());
				 syncMappingsForAsset(t.getAssetId());
				if (t.getAssetId() != null && t.getServiceTypeId() != null) {
					VendorServiceTypeMapping existing = serviceTypeMappingRepository
						.findByServiceTypeIdAndAssetId(t.getServiceTypeId(), t.getAssetId());

					if (existing == null) {
						VendorServiceTypeMapping mapping = new VendorServiceTypeMapping();
						mapping.setId(ConfigUtil.generatePrimaryKey());
						mapping.setAssetId(t.getAssetId());
						mapping.setServiceTypeId(t.getServiceTypeId());
						serviceTypeMappingRepository.save(mapping);
					}
					
				}
			
				if (t.getServiceTypeId() != null) {
					serviceTypeRepository.findById(t.getServiceTypeId())
						.ifPresent(vst -> t.setServiceType(vst.getServiceType()));
				}
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(optional.get());
			}
			
		} catch (Exception e) {
			result.setCode("1111");
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

// 	@Override
// public Result<VendorService> delete(String id) {
//     Result<VendorService> result = new Result<>();
//     try {
//         Optional<VendorService> optional = repository.findById(id);
//         if (optional.isPresent()) {
//             VendorService vendorService = optional.get();
//             if ("INACTIVE".equals(vendorService.getStatus())) {
//                 vendorService.setStatus("Active");
//                 result.setMessage("Service Activated Successfully");
//             } else {
//                 vendorService.setStatus("Inactive");
//                 result.setMessage("Service Deactivated Successfully");
//             }
//             repository.save(vendorService);
//             result.setCode("0000");
//         } else {
//             result.setCode("1111");
//             result.setMessage("Service Not Found");
//         }
//     } catch (Exception e) {
//         result.setCode("1111");
//         logger.error(StringIteration.SPACE, e);
//     }
//     return result; 
// }
	
@Override
public Result<VendorService> delete(String id) {
    Result<VendorService> result = new Result<>();
    try {
        Optional<VendorService> optional = repository.findById(id);
        if (optional.isPresent()) {
            VendorService vendorService = optional.get();

          
            if ("INACTIVE".equalsIgnoreCase(vendorService.getStatus())) {
                vendorService.setStatus("Active");
                result.setMessage("Service Activated Successfully");
            } else {
                vendorService.setStatus("Inactive");
                result.setMessage("Service Deactivated Successfully");
            }

            repository.save(vendorService);
            result.setCode("0000");
			result.setData(vendorService);

        } else {
            result.setCode("1111");
            result.setMessage("Service Not Found");
        }
    } catch (Exception e) {
        result.setCode("1111");
        logger.error(StringIteration.SPACE, e);
    }
    return result; 
}	


public void updateKey(Map<String, BiConsumer<VendorService, Cell>> columnPropertyMapping) {
    columnPropertyMapping.put("assetId",
            (vs, cell) -> vs.setAssetId(cell.getStringCellValue()));
    columnPropertyMapping.put("serviceTypeId",
            (vs, cell) -> vs.setServiceTypeId(cell.getStringCellValue()));
    columnPropertyMapping.put("serviceExpiry",
            (vs, cell) -> {
        
                if (cell.getCellType() == CellType.NUMERIC) {
                    vs.setServiceExpiry(cell.getLocalDateTimeCellValue().toLocalDate().toString());
                } else {
                    vs.setServiceExpiry(cell.getStringCellValue());
                }
            });
    columnPropertyMapping.put("status",
            (vs, cell) -> vs.setStatus(cell.getStringCellValue()));
    columnPropertyMapping.put("vendor",
            (vs, cell) -> vs.setVendor(cell.getStringCellValue()));
    columnPropertyMapping.put("cost",
            (vs, cell) -> vs.setCost(cell.getNumericCellValue()));
    columnPropertyMapping.put("description",
            (vs, cell) -> vs.setDescription(cell.getStringCellValue()));
    columnPropertyMapping.put("serviceName",
            (vs, cell) -> vs.setServiceName(cell.getStringCellValue()));
    columnPropertyMapping.put("glAccount",
            (vs, cell) -> vs.setGlAccount(cell.getStringCellValue()));
}	

public ResponseEntity<VendorServiceImportResponse> fileReader(MultipartFile file, String sheetIndex)
        throws FileNotFoundException, IOException {

    User user = userRepository.findByEmail(SecurityUtil.getUserName());

    if (user != null) {

        FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
        XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
        List<VendorService> services = new ArrayList<>();
        XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
        Map<String, BiConsumer<VendorService, Cell>> columnPropertyMapping = new HashMap<>();
        updateKey(columnPropertyMapping);

        int rowIndex = 0;
        for (Row row : sheet) {
            if (rowIndex == 0) { rowIndex++; continue; }

            VendorService vendorService = new VendorService();
            for (Cell cell : row) {
                int columnIndex = cell.getColumnIndex();
                String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
                if (columnPropertyMapping.containsKey(columnName.trim())) {
                    columnPropertyMapping.get(columnName.trim()).accept(vendorService, cell);
                    vendorService.setCreatedOn(new Date());
                }
            }

          
            if (vendorService.getAssetId() == null || vendorService.getAssetId().isBlank() ||
                vendorService.getServiceTypeId() == null || vendorService.getServiceTypeId().isBlank()) {
                rowIndex++;
                continue;
            }

            services.add(vendorService);
            rowIndex++;
        }
        fileInputStream.close();
        workbook.close();

        if (!CollectionUtils.isNullOrEmpty(services)) {

            List<String> duplicates    = new ArrayList<>();
            List<VendorService> newServices = new ArrayList<>();

            for (VendorService vs : services) {
                boolean isDuplicate = repository.existsByAssetIdAndServiceTypeIdAndVendor(
                        vs.getAssetId(),
                        vs.getServiceTypeId(),
                        vs.getVendor()
                );

                if (isDuplicate) {
                    duplicates.add(String.format(
                        "assetId='%s', serviceTypeId='%s', vendor='%s'",
                        vs.getAssetId(), vs.getServiceTypeId(), vs.getVendor()
                    ));
                } else {
                    newServices.add(vs);
                }
            }

        
            if (newServices.isEmpty()) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    new VendorServiceImportResponse(
                        "FAILED",
                        "Import failed. All " + services.size() + " records already exist. No data was saved.",
                        0,
                        services.size(),
                        duplicates,
                        new ArrayList<>()
                    )
                );
            }

           
            String maxId = repository.findMaxServiceId();
            int nextId = (maxId == null || !maxId.startsWith("VS")) ? 1
                         : Integer.parseInt(maxId.replace("VS", "")) + 1;

            for (VendorService vs : newServices) {
                CommonUtil.setCreatedOn(vs);
                vs.setCreatedBy(user.getUserId());
                vs.setModifiedBy(user.getUserId());
                vs.setServiceId(String.format("VS%03d", nextId));
                repository.save(vs);
                nextId++;
            }

           
            if (!duplicates.isEmpty()) {
                return ResponseEntity.status(HttpStatus.OK).body(
                    new VendorServiceImportResponse(
                        "PARTIAL",
                        newServices.size() + " record(s) saved successfully. " +
                        duplicates.size() + " duplicate record(s) were skipped.",
                        newServices.size(),
                        duplicates.size(),
                        duplicates,
                        newServices
                    )
                );
            }

          
            return ResponseEntity.status(HttpStatus.OK).body(
                new VendorServiceImportResponse(
                    "SUCCESS",
                    "Import successful. All " + newServices.size() + " records saved.",
                    newServices.size(),
                    0,
                    new ArrayList<>(),
                    newServices
                )
            );
        }
    }

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
        new VendorServiceImportResponse(
            "FAILED", "No valid data found in the uploaded file.",
            0, 0, new ArrayList<>(), new ArrayList<>()
        )
    );
}

    
    
    private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	
public Page<VendorService> vendorPagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(
            t.getPage(),
            t.getSize()
    );

    Page<VendorService> page;

    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch())) {
        page = repository.findBySearchData(t.getSearch(), pageable);
    } else {
        page = repository.findAllPages(pageable);
    }

    page.getContent().forEach(vendorService -> {
        if (vendorService.getAssetId() != null) {
            syncMappingsForAsset(vendorService.getAssetId());
        }

		 if (vendorService.getServiceExpiry() != null && !vendorService.getServiceExpiry().isEmpty()) {
        try {
            LocalDate expiryDate = LocalDate.parse(vendorService.getServiceExpiry(),
                    DateTimeFormatter.ofPattern("yyyy-MM-dd")); 
            if (LocalDate.now().isAfter(expiryDate)) {
                vendorService.setStatus("Inactive");
            } else {
                vendorService.setStatus("Active");
            }
        } catch (Exception e) {
            System.out.println("Invalid expiry date format for serviceId: " + vendorService.getServiceId());
        }
    }
	 
    });

    return page;
}

public Result<List<VendorService>> getAllActiveServices() {
    Result<List<VendorService>> result = new Result<>();
    try {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            List<VendorService> list = repository.findByStatusIgnoreCase("active");

            if (list == null || list.isEmpty()) {
                result.setMessage("No active services found");
                return result;
            }

            list.forEach(service -> {
                if (service.getServiceTypeId() != null) {
                    serviceTypeRepository
                            .findById(service.getServiceTypeId())
                            .ifPresent(type -> service.setServiceType(type.getServiceType()));
                }
            });

            result.setData(list);
            result.setMessage("Success");
        } else {
            result.setMessage("Unauthorized user");
        }
    } catch (Exception e) {
        logger.error("Error fetching active vendor services", e);
        result.setMessage("Error fetching active vendor services");
    }
    return result;
}
public Result<List<VendorService>> getActiveByAssetId(String assetId) {
    Result<List<VendorService>> result = new Result<>();
    try {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            List<VendorService> list = repository.findByAssetIdAndStatusIgnoreCase(assetId, "active");

            if (list == null || list.isEmpty()) {
                result.setMessage("No active services found for assetId: " + assetId);
                return result;
            }

            list.forEach(service -> {
                if (service.getServiceTypeId() != null) {
                    serviceTypeRepository
                            .findById(service.getServiceTypeId())
                            .ifPresent(type -> service.setServiceType(type.getServiceType()));
                }
            });

            result.setData(list);
            result.setMessage("Success");
        } else {
            result.setMessage("Unauthorized user");
        }
    } catch (Exception e) {
        logger.error("Error fetching active vendor services for assetId: " + assetId, e);
        result.setMessage("Error fetching active vendor services");
    }
    return result;
}

public Result<String> syncMappingsForAsset(String assetId) {
    Result<String> result = new Result<>();
    try {
        
        List<VendorService> services = repository.findByAssetId(assetId);  

        if (services.isEmpty()) {
            result.setCode(StringIteration.SUCCESS_CODE);
            result.setMessage("No services found for asset: " + assetId);
            return result;
        }
        List<VendorServiceTypeMapping> existingMappings = serviceTypeMappingRepository
            .findAllByAssetId(assetId);

        Set<String> alreadyMapped = existingMappings.stream()
            .map(VendorServiceTypeMapping::getServiceTypeId)
            .collect(Collectors.toSet());

       
        List<VendorServiceTypeMapping> toInsert = services.stream()
            .filter(s -> s.getServiceTypeId() != null)
            .filter(s -> !alreadyMapped.contains(s.getServiceTypeId()))
            .map(s -> {
                VendorServiceTypeMapping m = new VendorServiceTypeMapping();
                m.setId(ConfigUtil.generatePrimaryKey());
                m.setAssetId(assetId);
                m.setServiceTypeId(s.getServiceTypeId());
                return m;
            })
            .collect(Collectors.toList());

        if (!toInsert.isEmpty()) {
            serviceTypeMappingRepository.saveAll(toInsert);
        }

        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage("Inserted " + toInsert.size() + " new mappings for asset: " + assetId);

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}
}
