package com.inspoworks.ats.api.masters.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.LostAsset;
import com.inspoworks.ats.api.masters.repository.LostAssetRepository;

@Service
public class LostAssetService implements BaseService<LostAsset, String>{

	@Autowired
	private LostAssetRepository repository;
	
	
	@Override
	public List<LostAsset> findAll() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public LostAsset findById(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<LostAsset> create(LostAsset t) {
		Result<LostAsset> result = new Result<LostAsset>();
		
		
		LostAsset asset = repository.findByAssetId(t.getAssetId());
		
		if(asset==null) {
			
 			t.setId(CommonUtil.getID("ALS", repository.count()));
			t.setAssetId(t.getAssetId());
			
			repository.save(t);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(t);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
			
		}
		else {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setData(t);
			result.setMessage("Asset Already Exists");
		}
		 
		
 		return result;
	}

	@Override
	public Result<LostAsset> update(LostAsset t) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<LostAsset> delete(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	public LostAsset findByAssetId(String assetId) {
		LostAsset lostAsset=repository.findByAssetId(assetId);
		return lostAsset;
	}

}
