package com.inspoworks.ats.api.masters.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.DonateAsset;
import com.inspoworks.ats.api.masters.repository.DonateAssetRepository;

@Service
public class DonateAssetService implements BaseService<DonateAsset, String>{

		
	@Autowired
	private DonateAssetRepository repository;
	
	@Override
	public List<DonateAsset> findAll() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public DonateAsset findById(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<DonateAsset> create(DonateAsset t) {
		Result<DonateAsset> result = new Result<DonateAsset>();
		
			
		DonateAsset asset = repository.findByAssetId(t.getAssetId());
		
		if(asset == null) {
			
			t.setId(CommonUtil.getID("ADO", repository.count()));
			t.setAssetId(t.getAssetId());
			repository.save(t);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(t);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
			
		}
		else {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setData(t);
			result.setMessage("Asset already Exist");
		}
		 
		
 		return result;
	}

	@Override
	public Result<DonateAsset> update(DonateAsset t) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<DonateAsset> delete(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	public DonateAsset findByAssetId(String assetId) {
		DonateAsset donateAsset=repository.findByAssetId(assetId);
		return donateAsset;
	}

	

}
