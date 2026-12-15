package com.inspoworks.ats.api.masters.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.DisposeAsset;
import com.inspoworks.ats.api.masters.repository.DisposeAssetRepository;

@Service
public class DisposeAssetService implements BaseService<DisposeAsset, String>{

	@Autowired
	private DisposeAssetRepository repository;
	
	@Override
	public List<DisposeAsset> findAll() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public DisposeAsset findById(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<DisposeAsset> create(DisposeAsset t) {
		Result<DisposeAsset> result = new Result<DisposeAsset>();
		
		
		DisposeAsset asset = repository.findByAssetId(t.getAssetId());
		
		if(asset == null) {
			
			t.setId(CommonUtil.getID("ADP", repository.count()));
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
	public Result<DisposeAsset> update(DisposeAsset t) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<DisposeAsset> delete(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	public DisposeAsset findByAssetId(String assetId) {
		DisposeAsset disposeAsset=repository.findByAssetId(assetId);
		return disposeAsset;
	}

}
