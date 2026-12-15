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
import java.util.UUID;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.util.CollectionUtils;
import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Country;
import com.inspoworks.ats.api.masters.repository.CountryRepository;
import com.inspoworks.ats.api.masters.repository.StateRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil; 
import com.inspoworks.ats.api.masters.model.State;
import org.springframework.transaction.annotation.Transactional;
@Component
public class CountryService implements BaseService<Country, String> {

	private Logger logger = LogManager.getLogger(CountryService.class);

	@Autowired(required = true)
	CountryRepository countryRepository;

	@Autowired
	private UserRepository repository;

	@Autowired
	private StateRepository stateRepository;
	@Override
	public List<Country> findAll() {
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
				List<Country> countries = countryRepository.findByStatusIgnoreCase("active");
//				mongoOperations.find(new Query(Criteria.where(Constants.ORIGIN).is(user.getOrgId())), Country.class);
				if(!countries.isEmpty()) {
					return countries.stream().sorted(Comparator.comparing(Country::getCreatedOn,Comparator.reverseOrder())).collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return Collections.emptyList();
	}

	@Override
	public Country findById(String id) {
		try {
			Optional<Country> option = countryRepository.findById(id);
			if (option.isPresent()) {
				return option.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
public Result<Country> create(Country t) {
    Result<Country> result = new Result<>();
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            // List<Country> countries = countryRepository.findByCountryNameAndCountryCode(t.getCountryName(), t.getCountryCode());
            List<Country> countries = countryRepository
        .findByCountryNameIgnoreCaseAndCountryCodeIgnoreCase(
                t.getCountryName().trim(), t.getCountryCode().trim());
			if (countries.isEmpty()) {
                t.setCreatedOn(new Date());
                t.setStatus("Active");

                // FIXED: use maxSequence instead of count to avoid ID collision
                Long maxSeq = countryRepository.findMaxSequence();
                long nextSeq = (maxSeq == null ? 0L : maxSeq) + 1;
                t.setId(CommonUtil.getID("COU", nextSeq));

                Country c = countryRepository.save(t);
                result.setCode(StringIteration.SUCCESS_CODE);
                result.setMessage(StringIteration.COUNTRYCREATEDSUCCESSFULLY);
                result.setData(c);
				
            } else {
                 boolean hasActiveRecord = countries.stream()
        .anyMatch(c -> !c.getStatus().trim().equalsIgnoreCase("DELETE"));

                if (hasActiveRecord) {
                    // Active record exists — block creation
                    result.setCode(StringIteration.ERROR_CODE1);
                    result.setMessage(StringIteration.ALREADYEXIST);
                } else {
                    // Only DELETED records exist — allow creating a brand new record
                    t.setCreatedOn(new Date());
                    t.setStatus("Active");

                    Long maxSeq = countryRepository.findMaxSequence();
                    long nextSeq = (maxSeq == null ? 0L : maxSeq) + 1;
                    t.setId(CommonUtil.getID("COU", nextSeq));

                    Country c = countryRepository.save(t);
                    result.setCode(StringIteration.SUCCESS_CODE);
                    result.setMessage(StringIteration.COUNTRYCREATEDSUCCESSFULLY);
                    result.setData(c);
                }
            }
            return result;
        }
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return null;
}

@Override
public Result<Country> delete(String id) {
    Result<Country> result = new Result<>();
    try {
        // Optional<Country> tr = countryRepository.findById(id);

        // if (!tr.isPresent()) {
        //     result.setCode(StringIteration.ERROR_CODE1);
        //     result.setMessage("Country not found"); 
        //     return result;
        // }
		 Country country = countryRepository.findByIdAndStatus(id, "Active")
                .orElse(null);

        if (country == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Country not found or already inactive.");
            return result;
        }

        String countryCode = country.getCountryCode();
        List<State> linkedStates = stateRepository.findByCountryCode(countryCode);
        
        if (!linkedStates.isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Cannot delete. " + linkedStates.size() + " state(s) are linked to this country.");  
            return result;
        }

        // countryRepository.delete(tr.get());
		 country.setStatus("DELETE");
        countryRepository.save(country);
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage("Country " + id + " Delete successfully");  

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(e.getMessage());  
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}
	@Override
	public Result<Country> update(Country t) {
		Result<Country> result = new Result<>();
		try {

//			Query query = new Query();
//			query.addCriteria(Criteria.where("countryName").is(t.getCountryName()));

			List<Country> com = countryRepository.findByCountryName(t.getCountryName());

			if (com.isEmpty()) {
				Optional<Country> co = countryRepository.findById(t.getId());
				if (co.isPresent()) {
					t.setModifiedOn(new Date());
					t.setVersionNo(co.get().getVersionNo());
					Country ic = countryRepository.save(t);
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setMessage(Constants.SUCCESSFULLYUPDATED);
					result.setData(ic);
					return result;
				}
			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Already Exist");
				return result;
			}

		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	
	public Iterable<Map<String, String>> domainListValue() {
		try {
			return countryRepository.findAll().stream().map(o -> {
				HashMap<String, String> map = new HashMap<>();
				map.put(Constants.COUNTRYCODE, o.getCountryCode());
				map.put(Constants.COUNTRYNAME, o.getCountryName());
				return map;
			}).collect(Collectors.toList());
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	// public Stream<Country> findAllDetails() {
	// 	try {
	// 		List<Country> list = countryRepository.findAll();

	// 		return list.stream()
	// 		.sorted(Comparator.comparing(Country::getCreatedOn, Comparator.reverseOrder()));
	// 	} catch (Exception e) {
	// 		logger.error(StringIteration.SPACE, e);
	// 	}
	// 	return null;
	// }
	

	public List<Country> findAllDetails() {
    try {
        List<Country> list = countryRepository.findAll();

        return list.stream()
                .filter(c -> c.getCreatedOn() != null) 
                .sorted(Comparator.comparing(Country::getCreatedOn, Comparator.reverseOrder()))
                .collect(Collectors.toList());

    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return Collections.emptyList();
}
	

	public void updateKey(Map<String, BiConsumer<Country, Cell>> columnPropertyMapping) { 
		columnPropertyMapping.put("countryName", (Country, cell) -> Country.setCountryName(cell.getStringCellValue())); 
		columnPropertyMapping.put("countryCode", (Country, cell) -> Country.setCountryCode(cell.getStringCellValue()));  
	}
	

	public List<Country> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
		User user = repository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<Country> countries = new ArrayList<Country>(); 
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<Country, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    Country state = new Country();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(state, cell);
				        state.setCreatedOn(new Date());
				      }
			    }
 			   countries.add(state); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!CollectionUtils.isNullOrEmpty(countries)) {
				countries.forEach(countr->{
					countr.setId("C0000" + countryRepository.count() + 1);
					
 					countryRepository.save(countr);
				});	
			} 
			 return countries;
		}
		return new ArrayList<Country>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	public Page<Country> countryPagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return countryRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return countryRepository.findAllPages(pageable);
	    }
	}
	

}
