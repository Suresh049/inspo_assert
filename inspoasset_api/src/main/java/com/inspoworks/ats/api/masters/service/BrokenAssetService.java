package com.inspoworks.ats.api.masters.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.BrokenAsset;
import com.inspoworks.ats.api.masters.repository.BrokenAssetRepository;

@Service
public class BrokenAssetService implements BaseService<BrokenAsset, String>{

	@Autowired
	private BrokenAssetRepository repository;
	
	@Override
	public List<BrokenAsset> findAll() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public BrokenAsset findById(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<BrokenAsset> create(BrokenAsset t) {
		Result<BrokenAsset> result = new Result<BrokenAsset>();
		
		
		BrokenAsset asset = repository.findByAssetId(t.getAssetId());
		
		if(asset == null) { 
			
			t.setId(CommonUtil.getID("ABR", repository.count()));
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
	public Result<BrokenAsset> update(BrokenAsset t) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<BrokenAsset> delete(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	public BrokenAsset findByAssetId(String assetId) {
		BrokenAsset brokenAsset=repository.findByAssetId(assetId);
		return brokenAsset;
	}

}
