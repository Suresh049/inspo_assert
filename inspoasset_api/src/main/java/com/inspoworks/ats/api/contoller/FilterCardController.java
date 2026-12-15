package com.inspoworks.ats.api.contoller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.model.FilterCard;
import com.inspoworks.ats.api.service.FilterCardService;

@RestController
@CrossOrigin
public class FilterCardController implements BaseCrudController<FilterCard, String>{
	
	@Autowired
	private FilterCardService service;

	@Override
	public Iterable<FilterCard> findAll() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public FilterCard findById(String id) {
		// TODO Auto-generated method stub
		return null;
	}

		
	@PostMapping("/updateBulkFilterCard")  
	public List<FilterCard> bulk(@RequestBody List<FilterCard> t) {
		// TODO Auto-generated method stub
		return service.updatebulk(t);
	}
	
	
	@Override
	public Result<FilterCard> create(FilterCard t) {
		// TODO Auto-generated method stub
		return null;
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
