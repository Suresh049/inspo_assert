package com.inspoworks.ats.api.base.controller;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.GeneralDocument;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.GeneralDocumentService;

@RestController
public class GeneralDocumentController implements BaseCrudController<GeneralDocument, String>{

	public final GeneralDocumentService  documentService;
	
	private Logger logger = LogManager.getLogger(GeneralDocumentController.class);
	



	GeneralDocumentController(GeneralDocumentService documentService) {
		this.documentService = documentService;
	}
	@GetMapping("/generalDocument")
	@Override
	public Iterable<GeneralDocument> findAll() {
		try {

			return documentService.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@GetMapping("/generalDocument/{id}")
	@Override
	public GeneralDocument findById(@PathVariable String id) {
		try {

			return documentService.findById(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@PostMapping("/generalDocument")
	@Override
	public Result<GeneralDocument> create(@RequestBody GeneralDocument t) {
		try {

			return documentService.create(t);
		} catch (Exception e) {
           logger.error(StringIteration.SPACE,e);
		}

		return null;
	}

	@PutMapping("/generalDocument")
	@Override
	public Result<GeneralDocument> update(@RequestBody GeneralDocument t) {
		try {
			return documentService.update(t);
			
		} catch (Exception e) {

			logger.error(StringIteration.SPACE,e);
		}

		return null;
	}

	@DeleteMapping("/generalDocument/{id}")
	@Override
	public Result<GeneralDocument> delete(@PathVariable String id) {
		Result<GeneralDocument> result=null;
		
		try {
			return documentService.delete(id);
			
		} catch (Exception e) {

			logger.error(StringIteration.SPACE,e);
		}
		return result;
	}

}
