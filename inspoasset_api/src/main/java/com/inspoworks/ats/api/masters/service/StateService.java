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
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.State;
import com.inspoworks.ats.api.masters.repository.CityRepository;
import com.inspoworks.ats.api.masters.repository.StateRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil; 
import com.inspoworks.ats.api.masters.model.City;
@Component
public class StateService implements BaseService<State, String> {

	private Logger logger = LogManager.getLogger(StateService.class);

	@Autowired
	private UserRepository repository;

	@Autowired(required = true)
	private StateRepository stateRepository;
	@Autowired
	private CityRepository cityRepository;

	@Override
	public List<State> findAll() {
		try {
			return stateRepository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	@Override
	public State findById(String id) {
		try {
			Optional<State> option = stateRepository.findById(id);
			if (option.isPresent()) {
				return option.get();
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<State> create(State t) {
		Result<State> result = new Result<>();
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if (user != null) { 

				// List<State> state = stateRepository.findByStateNameAndStateCodeAndCountryCode(t.getStateName(), t.getStateCode(), t.getCountryCode());
 				            List<State> states = stateRepository.findByStateNameIgnoreCaseAndStateCodeIgnoreCaseAndCountryCodeIgnoreCase(
                    t.getStateName().trim(), t.getStateCode().trim(), t.getCountryCode().trim());

				System.err.println(states);
				if (states.isEmpty()) {

					CommonUtil.setCreatedOn(t);
					t.setStatus("Active"); 
					// t.setId(CommonUtil.getID("ST", stateRepository.count()));
					String maxId = stateRepository.findMaxStateId();
					long nextNumber = 1;
					if (maxId != null) {
						nextNumber = Long.parseLong(maxId.replace("ST", "")) + 1;
					}
					t.setId(CommonUtil.getID("ST", nextNumber));
					State c = stateRepository.save(t);
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setMessage(StringIteration.STATECREATEDSUCCESSFULLY);
					result.setData(c);
					return result;
				} else {
					  boolean hasActiveRecord = states.stream()
                        .anyMatch(s -> !s.getStatus().trim().equalsIgnoreCase("DELETE"));

                if (hasActiveRecord) {
                    // Active record exists — block creation
                    result.setCode(StringIteration.ERROR_CODE1);
                    result.setMessage(StringIteration.ALREADYEXIST);
                    return result;
                } else {
                    // Only DELETED records exist — allow creating a brand new record
                    CommonUtil.setCreatedOn(t);
                    t.setStatus("Active");
                    t.setId(CommonUtil.getID("ST", stateRepository.count()));

                    State c = stateRepository.save(t);
                    result.setCode(StringIteration.SUCCESS_CODE);
                    result.setMessage(StringIteration.STATECREATEDSUCCESSFULLY);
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
public Result<State> update(State t) {
    Result<State> result = new Result<>();
    try {
        List<State> state = stateRepository.findByStateNameAndStateCodeAndCountryCode(
                t.getStateName(), t.getStateCode(), t.getCountryCode());

        boolean isDuplicate = state.stream()
                .anyMatch(s -> !s.getId().equals(t.getId()));

        if (!isDuplicate) {
            Optional<State> sta = stateRepository.findById(t.getId());
            if (sta.isPresent()) {
                t.setModifiedOn(new Date());
                State st = stateRepository.save(t);
                result.setCode(StringIteration.SUCCESS_CODE);
                result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
                result.setData(st);
            } else {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("State not found");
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
public Result<State> delete(String id) {
    Result<State> result = new Result<>();
    try {
        // Log the attempt
        logger.info("Attempting to delete state with id: {}", id);
        
        // Find the state
        // Optional<State> tr = stateRepository.findById(id);

        // if (!tr.isPresent()) {
        //     logger.warn("State not found with id: {}", id);
        //     result.setCode(StringIteration.ERROR_CODE1);
        //     result.setMessage("State not found with id: " + id);
        //     return result;
        // }

        State state = stateRepository.findByIdAndStatus(id, "Active")
                .orElse(null);

        if (state == null) {
            logger.warn("State not found with id: {}", id);
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("State not found or already inactive.");
            return result;
        }

        // State state = tr.get();
        String stateCode = state.getStateCode();
        logger.info("Found state: {}, checking for linked cities", stateCode);
        
      
        List<City> linkedCities = cityRepository.findByStateCode(stateCode);
        
        if (!linkedCities.isEmpty()) {
            logger.warn("Cannot delete state {} - has {} linked cities", stateCode, linkedCities.size());
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage(String.format("Cannot delete state '%s'. %d city/cities are linked to this state.", 
                state.getStateName(), linkedCities.size()));
            return result;
        }

       
        // stateRepository.delete(state);
		   state.setStatus("DELETE");
        stateRepository.save(state);
        logger.info("Successfully Delete state with id: {}", id);
        
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage(id + StringIteration.DELETEDSUCCESSFULLY);

    } catch (DataIntegrityViolationException e) {
        logger.error("Database constraint violation while deleting state: {}", id, e);
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Cannot delete state due to database constraints. Please ensure no cities are linked.");
    } catch (Exception e) {
        logger.error("Unexpected error while deleting state: {}", id, e);
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage("Error deleting state: " + e.getMessage());
    }
    return result;
}

	public List<State> findByCountryCode(String countryCode) {
		try {
			
			User user = repository.findByEmail(SecurityUtil.getUserName());
			
			if(user!=null) {
				return stateRepository.findByCountryCode(countryCode );
			} 
			
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return Collections.emptyList();
	}

	public Iterable<Map<String, String>> domainListValue() {
		try {
			return stateRepository.findAll().stream().map(o -> {
				HashMap<String, String> map = new HashMap<>();
				map.put("stateCode", o.getStateCode());
				map.put("stateName", o.getStateName());
				map.put("countryCode", o.getCountryCode());
				return map;
			}).collect(Collectors.toList());
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public List<State> findAllDetails() {
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<State> list = stateRepository.findByStatusIgnoreCase("active");
//				mongoOperations.find(new Query(Criteria.where(Constants.ORGID).is(user.getOrgId())), State.class);
				if (!list.isEmpty()) {
					return list.stream().sorted(Comparator.comparing(State::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
	
	public void updateKey(Map<String, BiConsumer<State, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("stateCode", (state, cell) -> state.setStateCode(cell.getStringCellValue()));
		columnPropertyMapping.put("stateName", (state, cell) -> state.setStateName(cell.getStringCellValue())); 
		columnPropertyMapping.put("countryCode", (state, cell) -> state.setCountryCode(cell.getStringCellValue()));  
	}
	

	public List<State> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
		User user = repository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<State> states = new ArrayList<State>(); 
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<State, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    State state = new State();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(state, cell);
				        state.setCreatedOn(new Date());
				      }
			    }
 			   states.add(state); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!CollectionUtils.isNullOrEmpty(states)) {
				states.forEach(state->{
 					stateRepository.save(state);
				});	
			} 
			 return states;
		}
		return new ArrayList<State>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	public Page<State> statePagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return stateRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return stateRepository.findAllPages(pageable);
	    }
	}


}
