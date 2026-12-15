package com.inspoworks.ats.api.base.service;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.model.FirebasedNotifyToken;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.repository.FirebasedNotifyTokenRepository;
import com.inspoworks.ats.api.base.util.CommonUtil;

@Service
public class FirebasedNotifyTokenService implements BaseService<FirebasedNotifyToken, Long> {
	private Logger logger = LogManager.getLogger(FirebasedNotifyToken.class);
	
	public final FirebasedNotifyTokenRepository firebasedNotifyTokenRepository;



	FirebasedNotifyTokenService(FirebasedNotifyTokenRepository firebasedNotifyTokenRepository) {
		this.firebasedNotifyTokenRepository = firebasedNotifyTokenRepository;
	}
	@Override
	public List<FirebasedNotifyToken> findAll() {

		return null;
	}

	@Override
	public FirebasedNotifyToken findById(Long id) {

		return null;
	}

	@Override
	public Result<FirebasedNotifyToken> create(FirebasedNotifyToken t) {
		Result<FirebasedNotifyToken> result = new Result<>();
		try {
			t.setId(System.currentTimeMillis());
			CommonUtil.setCreatedOn(t);
        	firebasedNotifyTokenRepository.save(t);
			result.setCode("0000");
			result.setMessage("successfully created");
			result.setData(t);
			
		} catch (Exception e) {
			result.setCode("1111");
			logger.info("", e);
		}
		return result;
	}

	@Override
	public Result<FirebasedNotifyToken> update(FirebasedNotifyToken t) {

		return null;
	}

	@Override
	public Result<FirebasedNotifyToken> delete(Long id) {
		// TODO Auto-generated method stub
		return null;
	}

}
