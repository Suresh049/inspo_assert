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
import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.City;
import com.inspoworks.ats.api.masters.repository.CityRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil; 

@Component
public class CityService implements BaseService<City, String> {

	private Logger logger = LogManager.getLogger(CityService.class);

	public static final String SEQUENCE_NAME = "City_sequence";

 

	@Autowired(required = true)
	private CityRepository cityRepository;

	@Autowired
	private UserRepository repository;

	@Override
	public List<City> findAll() {
		try {
			return cityRepository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return Collections.emptyList();
	}

	@Override
	public City findById(String id) {
		try {
			// Optional<City> option = cityRepository.findById(id);
			Optional<City> option = cityRepository.findByIdAndStatus(id, "Active");

			if (option.isPresent()) {
				return option.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	// @Override
	// public Result<City> create(City t) {
	// 	Result<City> result = new Result<>();
	// 	try {
	// 		User user = repository.findByEmail(SecurityUtil.getUserName());
	// 		if (user != null) { 
	// 			List<City> state = cityRepository.findByCountryCodeAndStateCodeAndCityCodeAndCityName(t.getCountryCode(), t.getStateCode(), t.getCityCode(), t.getCityName());
 
	// 			if (state.isEmpty()) {
	// 				t.setCreatedOn(new Date());
	// 				t.setStatus("Active");
	// 				t.setId(CommonUtil.getID("CTY", cityRepository.count()));

	// 				City c = cityRepository.save(t);
	// 				result.setCode(StringIteration.SUCCESS_CODE);
	// 				result.setMessage(StringIteration.CITYCREATEDSUCCESSFULLY);
	// 				result.setData(c);
	// 				return result;
	// 			} else {
	// 				result.setCode(StringIteration.ERROR_CODE1);
	// 				result.setMessage("Already Exist");
	// 				return result;
	// 			}
	// 		}
	// 	} catch (Exception e) {
	// 		logger.error(StringIteration.SPACE, e);
	// 	}
	// 	return null;
	// }
@Override
public Result<City> create(City t) {
    Result<City> result = new Result<>();
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            List<City> cities = cityRepository.findByCountryCodeIgnoreCaseAndStateCodeIgnoreCaseAndCityCodeIgnoreCaseAndCityNameIgnoreCase(
                    t.getCountryCode().trim(), t.getStateCode().trim(),
                    t.getCityCode().trim(), t.getCityName().trim());

            Long maxSeq = cityRepository.findMaxSequence();
            long nextSeq = (maxSeq == null ? 0L : maxSeq) + 1;

            if (cities.isEmpty()) {
                t.setCreatedOn(new Date());
                t.setStatus("Active");
                t.setId(CommonUtil.getID("CTY", nextSeq));

                City c = cityRepository.save(t);
                result.setCode(StringIteration.SUCCESS_CODE);
                result.setMessage(StringIteration.CITYCREATEDSUCCESSFULLY);
                result.setData(c);
                return result;
            } else {
                boolean hasActiveRecord = cities.stream()
                        .anyMatch(c -> !c.getStatus().trim().equalsIgnoreCase("DELETE"));

                if (hasActiveRecord) {
                    result.setCode(StringIteration.ERROR_CODE1);
                    result.setMessage("Already Exist");
                    return result;
                } else {
                    t.setCreatedOn(new Date());
                    t.setStatus("Active");
                    t.setId(CommonUtil.getID("CTY", nextSeq));

                    City c = cityRepository.save(t);
                    result.setCode(StringIteration.SUCCESS_CODE);
                    result.setMessage(StringIteration.CITYCREATEDSUCCESSFULLY);
                    result.setData(c);
                    return result;
                }
            }
        }
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return null;
}
@Override
public Result<City> update(City t) {
    Result<City> result = new Result<>();
    try {
        List<City> cities = cityRepository.findByCountryCodeAndStateCodeAndCityCodeAndCityName(
                t.getCountryCode(), t.getStateCode(), t.getCityCode(), t.getCityName());

        boolean isDuplicate = cities.stream()
                .anyMatch(c -> !c.getId().equals(t.getId()));

        if (!isDuplicate) {
            Optional<City> ci = cityRepository.findById(t.getId());
            if (ci.isPresent()) {
                t.setModifiedOn(new Date());
                City c = cityRepository.save(t);
                result.setCode(StringIteration.SUCCESS_CODE);
                result.setMessage(StringIteration.UPDATEDSUCCESSFULLY);
                result.setData(c);
            } else {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("City not found");
            }
        } else {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Already Exist");
        }

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(e.getMessage());
        logger.error(StringIteration.SPACE, e);
    }
    return result; 
}
	@Override
	public Result<City> delete(String id) {
		Result<City> result = new Result<>();
		try {
			City city = cityRepository.findByIdAndStatus(id, "Active")
                .orElse(null);

        if (city == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("City not found or already inactive.");
            return result;
        }

        city.setStatus("DELETE");
        cityRepository.save(city);
		result.setCode(StringIteration.SUCCESS_CODE);
       result.setMessage(id + " marked as Delete successfully.");

		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public List<City> findByStateCode(String stateCode) {
		try {
			return cityRepository.findAllByStateCode(stateCode);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return Collections.emptyList();
	}

	public Iterable<Map<String, String>> domainListValue() {
		try {
			return cityRepository.findAll().stream().map(o -> {
				HashMap<String, String> map = new HashMap<>();
				map.put(Constants.CITYCODE, o.getCityCode());
				map.put(Constants.CITYNAME, o.getCityName());
				map.put(Constants.STATECODE, o.getStateCode());
				return map;
			}).collect(Collectors.toList());
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public List<City> findAllDetails() {
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
				List<City> list = cityRepository.findByStatusIgnoreCase("active");
//				mongoOperations.find(new Query(Criteria.where(Constants.ORGID).is(user.getOrgId())), City.class);
				if(!list.isEmpty()) {
					return list.stream().sorted(Comparator.comparing(City::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return Collections.emptyList();
	}
	
	public void updateKey(Map<String, BiConsumer<City, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("cityCode", (City, cell) -> City.setCityCode(cell.getStringCellValue()));
		columnPropertyMapping.put("cityName", (City, cell) -> City.setCityName(cell.getStringCellValue())); 
		columnPropertyMapping.put("stateCode", (City, cell) -> City.setStateCode(cell.getStringCellValue()));
		columnPropertyMapping.put("countryCode", (City, cell) -> City.setCountryCode(cell.getStringCellValue()));  

	}
	

	public List<City> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
		User user = repository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<City> cities = new ArrayList<City>(); 
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<City, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    City city = new City();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(city, cell);
				        city.setCreatedOn(new Date());
				      }
			    }
 			   cities.add(city); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!CollectionUtils.isNullOrEmpty(cities)) {
				cities.forEach(city->{
 					cityRepository.save(city);
				});	
			} 
			return cities;
		}
		return new ArrayList<City>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	public Page<City> cityPagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return cityRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return cityRepository.findAllPages(pageable);
	    }
	}


}
