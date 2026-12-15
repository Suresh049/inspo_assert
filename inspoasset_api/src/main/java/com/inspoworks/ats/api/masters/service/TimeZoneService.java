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
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.TimeZone;
import com.inspoworks.ats.api.masters.repository.TimeZoneRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Service
public class TimeZoneService implements BaseService<TimeZone, String> {

	private Logger logger = LogManager.getLogger(TimeZoneService.class);

	
	@Autowired(required = true)
	TimeZoneRepository repository;

	@Autowired
	private UserRepository userRepository;

	@Override
	public List<TimeZone> findAll() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
				List<TimeZone> countries = repository.findAll();
//				mongoOperations.find(new Query(Criteria.where(Constants.ORIGIN).is(user.getOrgId())), Country.class);
				if(!countries.isEmpty()) {
					return countries.stream().sorted(Comparator.comparing(TimeZone::getCreatedOn,Comparator.reverseOrder())).collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return Collections.emptyList();
	}

	@Override
	public TimeZone findById(String id) {
		try {
			Optional<TimeZone> option = repository.findById(id);
			if (option.isPresent()) {
				return option.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<TimeZone> create(TimeZone t) {
		Result<TimeZone> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) { 
				List<TimeZone> countries =  repository.findByTimeZoneNameAndTimeZoneCode(t.getTimeZoneName(),t.getTimeZoneCode());
 				if(countries.isEmpty()) {
					t.setCreatedOn(new Date()); 
	                t.setTimeZoneId(CommonUtil.getID("TZ", repository.count()));
					TimeZone c = repository.save(t);
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setMessage(StringIteration.TIMEZONECREATEDSUCCESSFULLY);
					result.setData(c);
				}
				else {
					result.setCode(StringIteration.ERROR_CODE1);
					result.setMessage(StringIteration.ALREADYEXIST);
					return result;				
				}
				
				return result;
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<TimeZone> update(TimeZone t) {
		Result<TimeZone> result = new Result<>();
		try {

//			Query query = new Query();
//			query.addCriteria(Criteria.where("countryName").is(t.getCountryName()));

			List<TimeZone> com = repository.findByTimeZoneName(t.getTimeZoneName());

			if (com.isEmpty()) {
				Optional<TimeZone> co = repository.findById(t.getTimeZoneId());
				if (co.isPresent()) {
					t.setModifiedOn(new Date());
					t.setVersionNo(co.get().getVersionNo());
					TimeZone ic = repository.save(t);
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

	@Override
	public Result<TimeZone> delete(String id) {
		Result<TimeZone> result = new Result<>();
		try {

			Optional<TimeZone> tr = repository.findById(id);

			if (tr.isPresent()) {
				repository.delete(tr.get());
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(id + StringIteration.TERRITORYDELETEDSUCCESSFULLY);

				return result;
			}

		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	
	public void updateKey(Map<String, BiConsumer<TimeZone, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("timeZoneCode", (time, cell) -> time.setTimeZoneCode(cell.getStringCellValue()));
		columnPropertyMapping.put("timeZoneName", (time, cell) -> time.setTimeZoneName(cell.getStringCellValue())); 
 	}
	

	public List<TimeZone> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
		User user = userRepository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<TimeZone> times = new ArrayList<TimeZone>(); 
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<TimeZone, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    TimeZone time = new TimeZone();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(time, cell);
				        time.setCreatedOn(new Date());
				      }
			    }
 			    times.add(time); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!times.isEmpty()) {
				times.forEach(time->{
 					repository.save(time);
				});	
			} 
			 return times;
		}
		return new ArrayList<TimeZone>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	
	
}
