package com.inspoworks.ats.api.security.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ibm.icu.util.TimeZone;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.masters.model.UserPreference;
import com.inspoworks.ats.api.masters.repository.UserPreferanceRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Service
public class UserPreferenceService implements BaseService<UserPreference, String> {

	
	@Autowired(required = true)
	private UserPreferanceRepository repository;
	
	@Autowired
	private UserRepository userRepository;
	
	@Override
	public List<UserPreference> findAll() { 
		return repository.findAll();
	}

	@Override
	public UserPreference findById(String id) { 
		Optional<UserPreference> userOption = repository.findById(id); ;
		if(userOption.isPresent()) {
			return userOption.get();
		} 
		return userOption.get();
	}
	
	public Result<UserPreference> findByUser() {
		Result<UserPreference> result = new Result<UserPreference>(); 
		User user = userRepository.findByEmail(SecurityUtil.getUserName());
		
		if(user==null){
			result.setData(null);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.USERNOTFOUND);
			return result; 
		}
		else {
			UserPreference userOption = repository.findByUserId(user.getUserId()); 
			if(userOption!=null) {
				  result.setCode(StringIteration.SUCCESS_CODE);
				  result.setMessage(StringIteration.SUCCESS_MESSAGE);
				  updateTimeZone(userOption);
				  result.setData(userOption);
			}
		}
		
	
		return result;	
	}

	@Override
	public Result<UserPreference> create(UserPreference t) {
		Result<UserPreference> result = new Result<UserPreference>(); 
		Optional<User> user = userRepository.findById(t.getUserId());
		
		if(!user.isPresent()){
			result.setData(null);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.USERNOTFOUND);
			return result; 
		}
		else {
			UserPreference userOption = repository.save(t);
			result.setData(userOption);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
			result.setCode(StringIteration.SUCCESS_CODE);
		}
		
		return result;
	}

	@Override
	public Result<UserPreference> update(UserPreference t) { 
 		Result<UserPreference> result = new Result<UserPreference>(); 
		User user = userRepository.findByEmail(SecurityUtil.getUserName());
		
		if(user==null){
			result.setData(null);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(StringIteration.USERNOTFOUND);
			return result; 
		}
		else {
			Optional<UserPreference> userPreference = repository.findById(t.getPreferenceId()); 
				if(!userPreference.isPresent()) {
					result.setData(null);
					result.setCode(StringIteration.ERROR_CODE1);
					result.setMessage("userPreference not found");
					return result; 
				} 
				UserPreference userOption = userPreference.get();
				if (t.getLanguage() != null) {
					userOption.setLanguage(t.getLanguage()); 
				}
				if (t.getCurrency() != null) {
					userOption.setCurrency(t.getCurrency()); 
				}
				if (t.getTimeZone() != null) {
					userOption.setTimeZone(t.getTimeZone());
				}
				if (t.getDateFormat() != null) {
					userOption.setDateFormat(t.getDateFormat());
				} 
				repository.save(userOption);
				result.setData(userOption);
				result.setMessage(StringIteration.SUCCESS_MESSAGE);
				result.setCode(StringIteration.SUCCESS_CODE); 
		}
		
		return result;
	}

	@Override
	public Result<UserPreference> delete(String id) { 
		Result<UserPreference> result = new Result<UserPreference>(); 
		Optional<UserPreference> userPreference = repository.findById(id);
		
		if(!userPreference.isPresent()){ 
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("userPreference not found");
			return result; 
		}
		else {
			repository.deleteById(id); 
			result.setMessage(StringIteration.DELETEDSUCCESSFULLY);
			result.setCode(StringIteration.SUCCESS_CODE);
		}
		
		return result;
	}

	public List<String> findTimeZonesByCountryCode(String countryCode) { 
		return new ArrayList<String>(Arrays.asList(TimeZone.getAvailableIDs(countryCode)));
	}
	
	public void updateTimeZone(UserPreference userOption) {
		System.err.println(userOption);
		LocalDateTime localDateTime = LocalDateTime.now(ZoneId.of(userOption.getTimeZone())); 
		String formater = localDateTime.format(DateTimeFormatter.ofPattern(userOption.getDateFormat()));
		userOption.setFormat(formater);
		userOption.setDate(localDateTime);
	}
	


	public LocalDateTime convertTimeZone(String userId , LocalDateTime dateTime) { 
 		UserPreference userOption = findByUserId(userId);
		if(userOption != null) {
			DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern(userOption.getDateFormat()); 
//			LocalDateTime.
            ZonedDateTime zone = dateTime.atZone(ZoneId.of(userOption.getTimeZone()));
            zone.format(dateTimeFormatter);
//            System.out.println(fomt + "  "+ new Date(fomt));
			System.err.println("Orginal -> " + dateTime + " " + "Converted -> " + zone); 
 			return zone.toLocalDateTime();
		}
		return LocalDateTime.now();
	}

	private UserPreference findByUserId(String userId) {
		return repository.findByUserId(userId); 
	}

}
