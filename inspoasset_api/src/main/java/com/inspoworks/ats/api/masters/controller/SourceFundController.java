package com.inspoworks.ats.api.masters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.SourceFund;
import com.inspoworks.ats.api.masters.service.SourceFundService;
import com.inspoworks.ats.api.model.Asset;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
@Controller
public class SourceFundController implements BaseCrudController<SourceFund, String>{
	
	@Autowired
	private SourceFundService fundService;
	
	@GetMapping("/funds")
	@Override
	public Iterable<SourceFund> findAll() {
		return fundService.findAll();
	}
	
	@GetMapping("/fund/{id}")
	@Override
	public SourceFund findById(@PathVariable String id) {
		return fundService.findById(id);
	}
	
	@PostMapping("/fund")
	@Override
	public Result<SourceFund> create(@RequestBody SourceFund t) {
		return fundService.create(t);
	}

	
	@PutMapping("/fund")
	@Override
	public Result<SourceFund> update(@RequestBody SourceFund t) {
		return fundService.update(t);
	}
	
	
	@DeleteMapping("fund/{id}")
	@Override
	public Result<SourceFund> delete(@PathVariable String id) {
		return fundService.delete(id);
	}
	
	@PostMapping("/fund/fileReader/{sheetIndex}")
	public List<SourceFund> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new SourceFund());
		}
			return fundService.fileReader(file , sheetIndex);
	}
	
	@PostMapping("/fund/page")
	public Page<SourceFund> fundPagination(@RequestBody PageRequestData t) {

		return fundService.fundPagination(t);
	}

}
