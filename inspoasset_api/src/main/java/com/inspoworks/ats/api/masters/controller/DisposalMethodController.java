package com.inspoworks.ats.api.masters.controller;

import java.io.IOException;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.DisposalMethod;
import com.inspoworks.ats.api.masters.service.DisposalMethodService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class DisposalMethodController implements BaseCrudController<DisposalMethod, String> {

	@Autowired
	private DisposalMethodService disposalMethodService;

	@GetMapping("/disposalMethod")
	@Override
	public Iterable<DisposalMethod> findAll() {
		return disposalMethodService.findAll();
	}

	@GetMapping("/disposalMethod/{id}")
	@Override
	public DisposalMethod findById(@PathVariable String id) {
		return disposalMethodService.findById(id);
	}

	@PostMapping("/disposalMethod")
	@Override
	public Result<DisposalMethod> create(@RequestBody DisposalMethod t) {
		return disposalMethodService.create(t);
	}

	@PutMapping("/disposalMethod")
	@Override
	public Result<DisposalMethod> update(@RequestBody DisposalMethod t) {
		return disposalMethodService.update(t);
	}

	@DeleteMapping("/disposalMethod/{id}")
	@Override
	public Result<DisposalMethod> delete(@PathVariable String id) {
		return disposalMethodService.delete(id);
	}


	
	@PostMapping("/disposal-method/page")
	public Page<DisposalMethod> findAllWithPagination(@RequestBody PageRequestData t) {

	    Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    return disposalMethodService.search(t.getSearch(), pageable);
	}
	
	@PostMapping("/disposalMethod/fileReader/{sheetIndex}")
	public Result<Object> fileReader(@RequestPart(name = "file", required = true) MultipartFile file,
			@PathVariable() String sheetIndex) throws IOException {
		if (file == null || StringUtils.isBlank(file.getOriginalFilename())
				|| !StringUtils.endsWithIgnoreCase(file.getOriginalFilename(), ".xlsx")) {
			return null;
		}
		return disposalMethodService.fileReader(file, sheetIndex);
	}
}
