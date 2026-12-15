package com.inspoworks.ats.api.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.model.FilterCard;
import com.inspoworks.ats.api.repository.FilterCardRepository;

@Service
public class FilterCardService implements BaseService<FilterCard, String>{
	@Autowired
	FilterCardRepository filterCardRepository;

	@Override
	public List<FilterCard> findAll() {
		return filterCardRepository.findAll();
	}

	@Override
	public FilterCard findById(String id) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<FilterCard> create(FilterCard t) {
		// TODO Auto-generated method stub
		return null;
	}
	
	public List<FilterCard> updatebulk(List<FilterCard> data){
			
		if(!data.isEmpty()) {
			
			data.stream().forEach(val->{
				System.err.println(val);
				val.setId(CommonUtil.getID());
				filterCardRepository.save(val);
			});
		
		}
		
		
		return data;
	}

	@Override
	public Result<FilterCard> update(FilterCard t) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Result<FilterCard> delete(String id) {
		// TODO Auto-generated method stub
		return null;
	}
	

}
