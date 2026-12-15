package com.inspoworks.ats.api.masters.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Department;
import com.inspoworks.ats.api.masters.repository.DepartmentRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import org.springframework.data.domain.Sort;
 
@Component
public class DepartmentService implements BaseService<Department, String> {

	public static final String SEQUENCE_NAME = "Department_sequence";

	@Autowired
	private UserRepository userRepository;

	private Logger logger = LogManager.getLogger(DepartmentService.class);

	@Autowired(required = true)
	private DepartmentRepository repository;

	@Autowired
    private AssetRepository assetRepository;

	@Override
	public List<Department> findAll() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
				List<Department> department = repository.findAll();
//				mongoOperations.find(new Query(Criteria.where(Constants.ORGID).is(user.getOrgId())), Department.class);
				if(!department.isEmpty()) {
					return department.stream().sorted(Comparator.comparing(Department::getCreatedOn,Comparator.reverseOrder())).collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return Collections.emptyList();
	}

	@Override
	public Department findById(String doctorId) {
		try {
			Optional<Department> option = repository.findById(doctorId);
			if (option.isPresent()) {
				return option.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
public Result<Department> create(Department t) {
    Result<Department> result = new Result<>();
    try {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            String trimmedName = t.getDepartmentName().trim();

            List<Department> list = repository.findByDepartmentNameIgnoreCase(trimmedName);

            if (!list.isEmpty()) {
                boolean hasActiveRecord = list.stream()
                        .anyMatch(d -> d.getStatus() != null &&
                                      !d.getStatus().trim().equalsIgnoreCase("DELETE"));
                if (hasActiveRecord) {
                    result.setCode("1111");
                    result.setMessage("Already exist");
                    return result;
                }
            }

            // No record OR all DELETE — create new
            t.setDepartmentName(trimmedName);
            t.setStatus("Active");

            Long maxSeq = repository.findMaxSequence();
            long nextSeq = (maxSeq == null ? 0L : maxSeq) + 1;
            t.setDepartmentId(CommonUtil.getID("DEP", nextSeq));

            CommonUtil.setCreatedOn(t);

            Department agent = repository.save(t);
            result.setCode(StringIteration.SUCCESS_CODE);
            result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
            result.setData(agent);
        }
    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(e.getMessage());
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}
	@Override
public Result<Department> update(Department t) {
    Result<Department> result = new Result<>();
    try {
        if (t.getDepartmentId() == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Department ID is required");
            return result;
        }

        Department existing = repository.findByDepartmentId(t.getDepartmentId());

        if (existing != null) {

            boolean nameChanged = !existing.getDepartmentName()
                                    .trim()
                                    .equalsIgnoreCase(t.getDepartmentName().trim());

            if (nameChanged) {
                List<Department> list = repository.findByDepartmentName(t.getDepartmentName().trim());

                boolean isDuplicate = list.stream()
                    .anyMatch(r -> !r.getDepartmentId().toString()
                                    .equals(t.getDepartmentId().toString()));

                if (isDuplicate) {
                    result.setCode(StringIteration.ERROR_CODE1);
                    result.setMessage("Already Exist");
                    result.setData(t);
                    return result;
                }
            }

          
            existing.setDepartmentName(t.getDepartmentName().trim());
            existing.setModifiedBy(SecurityUtil.getUserName());
            existing.setModifiedOn(new Date());
			existing.setDescription(t.getDescription());
			

            Department saved = repository.save(existing);

            result.setCode(StringIteration.SUCCESS_CODE);
            result.setMessage(StringIteration.UPDATEDSUCCESSFULLY);
            result.setData(saved);

        } else {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Department not found");
        }

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(e.getMessage());
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}

@Override
public Result<Department> delete(String id) {
    Result<Department> result = new Result<>();
    try {
        Department department = repository.findByDepartmentIdAndStatus(id, "Active")
                .orElse(null);

        if (department == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Department not found or already inactive.");
            return result;
        }

        List<Asset> assetsUsingDept = assetRepository.findAssetsByDepartment(id);
        if (!assetsUsingDept.isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Cannot delete. Department is assigned to "
                    + assetsUsingDept.size() + " asset(s).");
            return result;
        }

        department.setStatus("DELETE");
        repository.save(department);

        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage(id + " marked as DELETE successfully.");

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(e.getMessage());
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}


	// public Stream<Department> findAllDetails() {
	// 	try {
	// 		List<Department> list = repository.findAll();
	// 		return list.stream().sorted(Comparator.comparing(Department::getCreatedOn, Comparator.reverseOrder()));

	// 	} catch (Exception e) {
	// 		logger.error(StringIteration.SPACE, e);
	// 	}
	// 	return null;
	// }
	public List<Department> findAllDetails() {
    try {
        List<Department> list = repository.findByStatusIgnoreCase("active");

        return list.stream()
                .filter(d -> d.getCreatedOn() != null)
                .sorted(Comparator.comparing(Department::getCreatedOn, Comparator.reverseOrder()))
                .collect(Collectors.toList());

    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return Collections.emptyList();
}
	public List<Department> findBybranchId(String branch) {
		try {
			List<Department> departments = new ArrayList<>();
//			mongoOperations.find(new Query(Criteria.where("branchId").is(branch)), Department.class); 
			if(!departments.isEmpty()) {
				return departments;
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public void updateKey(Map<String, BiConsumer<Department, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("departmentName", (Department, cell) -> Department.setDepartmentName(cell.getStringCellValue()));
		columnPropertyMapping.put("departmentType", (Department, cell) -> Department.setImpact(cell.getStringCellValue())); 
		columnPropertyMapping.put("description", (Department, cell) -> Department.setDescription(cell.getStringCellValue()));  
	}
	

	public List<Department> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
		User user = userRepository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<Department> departments = new ArrayList<Department>(); 
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<Department, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    Department Department = new Department();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(Department, cell);
				        Department.setCreatedOn(new Date());
				      }
			    }
 			   departments.add(Department); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!CollectionUtils.isNullOrEmpty(departments)) {
				departments.forEach(Department->{
					Department.setDepartmentId("D0000" + repository.count()+1);
					
					Department.setCreatedBy(user.getEmail());
 					repository.save(Department);
				});	
			} 
			 return departments;
		}
		return new ArrayList<Department>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	public List<Department> findByDepartMentIdAndSiteId(String categoryId, String siteId) {
		List<Department> list=new ArrayList<Department>();
		if(null!=categoryId) {
		 list = repository.findAll();
		}else {
			list=repository.findByDepartmentIdAndSiteId(categoryId,siteId);
		}
		return list;
	}

public Page<Department> departmentPagination(PageRequestData t) {
    Sort sort = Sort.by(
        Sort.Order.desc("modifiedOn").nullsLast(),
        Sort.Order.desc("createdOn")
    );

    Pageable pageable = PageRequest.of(t.getPage(), t.getSize(), sort);

    if (t.getSearch() != null && !t.getSearch().isEmpty()) {
        return repository.findBySearchData(t.getSearch(), pageable);
    } else {
        return repository.findAllPages(pageable);
    }
}


}
