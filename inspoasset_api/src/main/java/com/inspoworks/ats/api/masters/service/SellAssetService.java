package com.inspoworks.ats.api.masters.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.SellAsset;
import com.inspoworks.ats.api.masters.repository.SellAssetRepository;

@Service
public class SellAssetService implements BaseService<SellAsset, String>{

	@Autowired
	private SellAssetRepository repository;
	
	@Override
	public List<SellAsset> findAll() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public SellAsset findById(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<SellAsset> create(SellAsset t) {
		Result<SellAsset> result = new Result<SellAsset>();
		
		
		SellAsset asset = repository.findByAssetId(t.getAssetId());
		
		if(asset == null) { 
			
 			t.setId(CommonUtil.getID("ASL", repository.count()));
			t.setAssetId(t.getAssetId());
			repository.save(t);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(t);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
			
		}
		else {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setData(t);
			result.setMessage("Asset already exists");
		}
		 
		
 		return result;
	}

	@Override
	public Result<SellAsset> update(SellAsset t) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<SellAsset> delete(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	public SellAsset findByAssetId(String assetId) {
		SellAsset sellAsset=repository.findByAssetId(assetId);
		return sellAsset;
	}

}
