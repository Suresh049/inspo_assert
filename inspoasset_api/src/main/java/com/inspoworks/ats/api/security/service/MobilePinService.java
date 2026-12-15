package com.inspoworks.ats.api.security.service;

import java.util.Base64;
import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.security.model.MobilePin;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.model.UserAuth;
import com.inspoworks.ats.api.security.repository.MobilePinRepository;
import com.inspoworks.ats.api.security.repository.UserAuthRepository;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Service
public class MobilePinService implements BaseService<MobilePin, Long>{
	
	Logger logger = LogManager.getLogger(MobilePinService.class);
	
	public final MobilePinRepository mobilePinRepository;
	
	public final UserAuthRepository userAuthRepository;
	
	public final UserRepository userRepository;
	
	@Autowired
	public MobilePinService(MobilePinRepository mobilePinRepository,UserAuthRepository userAuthRepository , UserRepository userRepository ) {
		this.mobilePinRepository = mobilePinRepository;
		this.userAuthRepository = userAuthRepository;
		this.userRepository = userRepository ;
	}

	@Override
	public List<MobilePin> findAll() {
		
		return null;
	}

	@Override
	public MobilePin findById(Long id) {
		
		return null;
	}
	
public Result<MobilePin> checkPin() {
		
	Result<MobilePin> result = new Result<>();
	try {
		User us = userRepository.findByEmail(SecurityUtil.getUserName());
		if(us != null) { 
			Optional<MobilePin> pin = mobilePinRepository.findByUserId(us.getUserId());
			if(pin.isPresent()) {
				result.setCode(StringIteration.SUCCESS_CODE);				
				result.setMessage("pin Exist");
			}
			else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("pin does not exist");
			}
			return result;
		}
	} catch(Exception e){
		result.setCode(StringIteration.ERROR_CODE2);
		
		logger.error(e.getMessage());
	}
	return result;	
	
	}

	@Override
	public Result<MobilePin> create(MobilePin t) {	
		Result<MobilePin> result = new Result<>();
		try {
			User u = userRepository.findByEmail(SecurityUtil.getUserName());
			if(u != null) {  
				t.setPin(Base64.getEncoder().encodeToString(t.getPin().getBytes()));
				MobilePin mpin = mobilePinRepository.findByPin(t.getPin());
 				if(mpin == null) {	
					t.setUserId(u.getUserId()); 
					mobilePinRepository.save(t);
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setMessage(StringIteration.SUCCESS_MESSAGE);
				}
				else {
					result.setCode(StringIteration.ERROR_CODE1);
					result.setMessage("enter unique pin");
				} 
			}
			
		} 
		catch(Exception e){
			result.setCode("2222");
			System.err.println(e.getMessage());
			logger.error(e.getMessage());
		}
		return result;
	}

	@Override
	public Result<MobilePin> update(MobilePin t) {
		return null;
	}

	@Override
	public Result<MobilePin> delete(Long id) {
		return null;
	}
	
    public Result<MobilePin> loginBypin(String pin, String tenantId){
    	Result<MobilePin> result = new Result<>();
		try {
			MobilePin p = new MobilePin();
			if(pin != null && tenantId != null) {
				MobilePin mpin = mobilePinRepository.findByPin(pin);
				
				if(mpin != null) {
					UserAuth userAuth = userAuthRepository.findByUserId(mpin.getUserId()); 
					
					String originalInput = userAuth.getUserId();
					String encodedString = Base64.getEncoder().encodeToString(originalInput.getBytes());
					
					p.setUid(encodedString);
					p.setPass(userAuth.getPassword());
					
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setData(p);
					result.setMessage(StringIteration.SUCCESS_MESSAGE);
				
				}
				else {
					result.setCode(StringIteration.ERROR_CODE1);
					result.setMessage("Inavlid User");
				}
			}
			else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Inavlid User");
			}
			
			
		} 
		catch(Exception e){
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error(e.getMessage());
		}
		return result;
	
	}
    
    public String[] loginpin(String pin){
    	
		try {
			String[] credential = new String[3];
			if(pin != null) {
				pin = Base64.getEncoder().encodeToString(pin.getBytes());
				MobilePin mpin = mobilePinRepository.findByPin(pin);
				
				if(mpin != null) {
					UserAuth userAuth = userAuthRepository.findByUserId(mpin.getUserId()); 
					credential[0]= userAuth.getEmailId();
					credential[1]=new String(Base64.getDecoder().decode(userAuth.getPassword()));
					credential[2]= userAuth.getUserId();
					return credential;
				}
				
			}
			
			
			
		} 
		catch(Exception e){
			logger.error(e.getMessage());
			
		}
		return new String[0];
	
	}

}
