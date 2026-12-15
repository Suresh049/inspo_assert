package com.inspoworks.ats.api.base.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.GeneralDocument;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.repository.GeneralDocumentRepository;
import com.inspoworks.ats.api.base.util.CommonUtil;

@Service
public class GeneralDocumentService implements BaseService<GeneralDocument, String>{

	@Autowired
	private GeneralDocumentRepository  repository;
	
	private Logger logger = LogManager.getLogger(GeneralDocumentService.class);
	
	@Override
	public List<GeneralDocument> findAll() {

		try {
			return repository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	@Override
	public GeneralDocument findById(String id) {
		try {
			
		Optional<GeneralDocument> ct= repository.findById(id);
		if(ct.isPresent()) {
			return ct.get();
		}
		
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<GeneralDocument> create(GeneralDocument t) {
		Result<GeneralDocument> result = new Result<>();
		
		try {
			


		t.setDocId(CommonUtil.getID());
		
		t=repository.save(t);
		
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESS_MESSAGE);
			result.setData(t);
			return result;
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<GeneralDocument> update(GeneralDocument t) {
		
		Result<GeneralDocument> result = new Result<>();
		try {
	
			Optional<GeneralDocument> ct=repository.findById(t.getDocId());
		
		if(ct.isPresent()) {
			GeneralDocument c=ct.get();
			c.setDocContent(t.getDocContent());
			c = repository.save(c);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.GENERALDOCUMENTUPDATEDSUCCESSFULLY);
			result.setData(c);
			return result;
		}
		}
		catch(Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
	
	return null;
	
	}

	@Override
	public Result<GeneralDocument> delete(String id) {
		Result<GeneralDocument> result = new Result<>();
		try {

			Optional<GeneralDocument> tr=repository.findById(id);
			
			if(tr.isPresent()) {
				repository.delete(tr.get());
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(id + StringIteration.GENERALDOCUMENTDELETEDSUCCESSFULLY);
				
				return result; 
			}
			
			
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;

	}

}
