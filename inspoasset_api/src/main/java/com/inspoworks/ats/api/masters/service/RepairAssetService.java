package com.inspoworks.ats.api.masters.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.RepairAsset;
import com.inspoworks.ats.api.masters.repository.RepairAssetRepository;

@Service
public class RepairAssetService implements BaseService<RepairAsset, String> {

	@Autowired
	private RepairAssetRepository repository;
	
	@Override
	public List<RepairAsset> findAll() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public RepairAsset findById(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<RepairAsset> create(RepairAsset t) {
		Result<RepairAsset> result = new Result<RepairAsset>();
		
		
		RepairAsset asset = repository.findByAssetId(t.getAssetId());
		
		if(asset == null) {
			
 			t.setId(CommonUtil.getID("ARP", repository.count()));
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
	public Result<RepairAsset> update(RepairAsset t) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<RepairAsset> delete(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	public RepairAsset findByAssetId(String assetId) {
		RepairAsset repairAsset=repository.findByAssetId(assetId);
		return repairAsset;
	}

}
