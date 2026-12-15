package com.inspoworks.ats.api.masters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.DisposalMethod;
import com.inspoworks.ats.api.masters.model.Make;
import com.inspoworks.ats.api.masters.service.MakeService;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Controller
public class MakeController implements BaseCrudController<Make, String> {

	@Autowired
	private MakeService makeService;

	@GetMapping("/manufacturers")
	@Override
	public Iterable<Make> findAll() {
		return makeService.findAll();
	}

	@GetMapping("/manufacturers/active")
	public List<Make> findAllActive() {
		return makeService.findAllActive();
	}

	@GetMapping("/manufacturer/{id}")
	@Override
	public Make findById(@PathVariable String id) {
		return makeService.findById(id);
	}

	@PostMapping("/manufacturer")
	@Override
	public Result<Make> create(@RequestBody Make t) {
		return makeService.create(t);
	}

	@PutMapping("/manufacturer")
	@Override
	public Result<Make> update(@RequestBody Make t) {
		return makeService.update(t);
	}

	@DeleteMapping("/manufacturer/{id}")
	@Override
	public Result<Make> delete(@PathVariable String id) {
		return makeService.delete(id);
	}

	@PostMapping("/manufacturer/fileReader/{sheetIndex}")
	public List<Make> fileReader(@RequestPart(name = "file", required = true) MultipartFile file,
			@PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if (!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new Make());
		}
		return makeService.fileReader(file, sheetIndex);
	}
	@PostMapping("/manufacturer/page")
	public Page<Make> findAllWithPagination(@RequestBody PageRequestData t) {

	    Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    return makeService.search(t.getSearch(), pageable);
	}
}
