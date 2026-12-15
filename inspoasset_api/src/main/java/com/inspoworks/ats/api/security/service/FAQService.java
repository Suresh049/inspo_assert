package com.inspoworks.ats.api.security.service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.security.model.FAQ;
import com.inspoworks.ats.api.security.repository.FAQRepository;

@Service
public class FAQService implements BaseService<FAQ, String> {

	@Autowired
	private FAQRepository faqRepository;
	


	public List<FAQ> findAll() {
		return faqRepository.findAll().stream()
				.sorted(Comparator.comparing(FAQ::getCreatedOn, Comparator.reverseOrder()))
                .collect(Collectors.toList());
	}

	
	public Result<FAQ> create(FAQ s) {
		Result<FAQ> result = new Result<>();
		result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
		result.setCode(StringIteration.SUCCESS_CODE);
		try {
			CommonUtil.setCreatedOn(s);
			s.setFaqId(CommonUtil.getID());
			FAQ a = faqRepository.save(s);
			result.setData(a);
		} catch (Exception e) {
			result.setMessage(Constants.ERROR + e);
			result.setCode(StringIteration.ERROR_CODE1);
		}
		return result;
	}

	@Override
	public FAQ findById(String id) {
		Optional<FAQ> option=faqRepository.findById(id);
		
		if(option.isPresent()) {
			return option.get();
		}
		return null;
	}

	@Override
	public Result<FAQ> update(FAQ t) {
		Result<FAQ> result = new Result<>();
	
		try {
	
			Optional<FAQ> ct=faqRepository.findById(t.getFaqId());
		
		if(ct.isPresent()) {
			FAQ c=ct.get();
			
			c.setAnswer(t.getAnswer());
			c.setQuestion(t.getQuestion());
			c.setType(t.getType());
			
			c = faqRepository.save(c);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.UPDATEDSUCCESSFULLY);
			result.setData(c);
			return result;
		}
		} catch (Exception e) {
			result.setMessage(Constants.ERROR );
			result.setCode(StringIteration.ERROR_CODE1);
		}
		return result;
	}

	@Override
	public Result<FAQ> delete(String id) {

		Result<FAQ> result = new Result<>();
	
		try {
		      Optional<FAQ> tr=faqRepository.findById(id);
				if(tr.isPresent()) {
					faqRepository.delete(tr.get());
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setMessage(id +StringIteration.DELETEDSUCCESSFULLY );
					return result; 
				}
				 
			
			} catch (Exception e) {
			result.setMessage(Constants.ERROR );
			result.setCode(StringIteration.ERROR_CODE1);
		}
		return result;

	}

}
