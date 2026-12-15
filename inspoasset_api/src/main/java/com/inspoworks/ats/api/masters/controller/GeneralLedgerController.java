package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.GeneralLedger;
import com.inspoworks.ats.api.masters.service.GeneralLedgerService;
import com.inspoworks.ats.api.model.Asset;
@RestController
public class GeneralLedgerController implements BaseCrudController<GeneralLedger, String>{
	
	
	@Autowired
	private GeneralLedgerService generalLedgerService;

	@GetMapping("/generalLedgers")
	@Override
	public Iterable<GeneralLedger> findAll() {
		return generalLedgerService.findAll();
	}

	@GetMapping("/generalLedger/{id}")
	@Override
	public GeneralLedger findById(@PathVariable String id) {
		return generalLedgerService.findById(id);
	}

	@PostMapping("/generalLedger")
	@Override
	public Result<GeneralLedger> create(@RequestBody GeneralLedger t) {
		return generalLedgerService.create(t);
	}

	@PutMapping("/generalLedger")
	@Override
	public Result<GeneralLedger> update(@RequestBody GeneralLedger t) {
		return generalLedgerService.update(t);
	}

	@DeleteMapping("/generalLedger/{id}")
	@Override
	public Result<GeneralLedger> delete(@PathVariable String id) {
		return generalLedgerService.delete(id);
	}

	@PostMapping("/generalLedger/fileReader/{sheetIndex}")
	public List<GeneralLedger> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new GeneralLedger());
		}
			return generalLedgerService.fileReader(file , sheetIndex);
	}
	
	@PostMapping("/general-ledger/page")
	public Page<GeneralLedger> generalLedgerPagination(@RequestBody PageRequestData t) {

		return generalLedgerService.generalLedgerPagination(t);
	}
}
